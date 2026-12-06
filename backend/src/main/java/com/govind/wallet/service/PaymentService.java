package com.govind.wallet.service;

import java.math.BigDecimal;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.govind.wallet.config.PaymentProperties;
import com.govind.wallet.config.WalletProperties;
import com.govind.wallet.dto.request.CreatePaymentOrderRequest;
import com.govind.wallet.dto.request.RazorpayVerifyRequest;
import com.govind.wallet.dto.response.PaymentOrderResponse;
import com.govind.wallet.dto.response.PaymentResultResponse;
import com.govind.wallet.entity.PaymentOrder;
import com.govind.wallet.entity.User;
import com.govind.wallet.entity.Wallet;
import com.govind.wallet.enums.PaymentGatewayType;
import com.govind.wallet.enums.PaymentStatus;
import com.govind.wallet.exception.InvalidRequestException;
import com.govind.wallet.exception.PaymentVerificationException;
import com.govind.wallet.exception.ResourceNotFoundException;
import com.govind.wallet.gateway.GatewayOrder;
import com.govind.wallet.gateway.PaymentGatewayResolver;
import com.govind.wallet.gateway.RazorpayGateway;
import com.govind.wallet.gateway.StripeGateway;
import com.govind.wallet.repository.PaymentOrderRepository;
import com.govind.wallet.util.MoneyUtils;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Top-up flow:
 * 1. createOrder   -> order created at gateway, saved as CREATED
 * 2. user pays on gateway page
 * 3. verify / confirm (from frontend) or webhook (from gateway) -> completePayment
 *
 * completePayment is idempotent, so the wallet is credited only once even if
 * both the frontend call and the webhook reach us.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentOrderRepository paymentOrderRepository;
    private final PaymentGatewayResolver gatewayResolver;
    private final RazorpayGateway razorpayGateway;
    private final StripeGateway stripeGateway;
    private final WalletService walletService;
    private final UserService userService;
    private final PaymentProperties paymentProperties;
    private final WalletProperties walletProperties;

    @Transactional
    public PaymentOrderResponse createOrder(Long userId, CreatePaymentOrderRequest request) {
        BigDecimal amount = MoneyUtils.normalize(request.amount());
        validateTopUpAmount(amount);
        User user = userService.getUser(userId);

        PaymentOrder paymentOrder = new PaymentOrder();
        paymentOrder.setUser(user);
        paymentOrder.setGateway(request.gateway());
        paymentOrder.setAmount(amount);
        paymentOrder.setCurrency(paymentProperties.currency());
        paymentOrderRepository.save(paymentOrder);

        GatewayOrder gatewayOrder = gatewayResolver.resolve(request.gateway()).createOrder(paymentOrder);
        paymentOrder.setGatewayOrderId(gatewayOrder.gatewayOrderId());

        String keyId = request.gateway() == PaymentGatewayType.RAZORPAY ? razorpayGateway.getKeyId() : null;
        return new PaymentOrderResponse(
                paymentOrder.getId(),
                paymentOrder.getGateway(),
                gatewayOrder.gatewayOrderId(),
                amount,
                MoneyUtils.toPaise(amount),
                paymentOrder.getCurrency(),
                keyId,
                gatewayOrder.checkoutUrl());
    }

    @Transactional
    public PaymentResultResponse verifyRazorpayPayment(Long userId, RazorpayVerifyRequest request) {
        PaymentOrder paymentOrder = findOrderForUpdate(request.razorpayOrderId());
        checkOwner(paymentOrder, userId);

        boolean valid = razorpayGateway.isPaymentSignatureValid(
                request.razorpayOrderId(), request.razorpayPaymentId(), request.razorpaySignature());
        if (!valid) {
            throw new PaymentVerificationException("Invalid payment signature");
        }

        return completePayment(paymentOrder, request.razorpayPaymentId());
    }

    @Transactional
    public PaymentResultResponse confirmStripePayment(Long userId, String sessionId) {
        PaymentOrder paymentOrder = findOrderForUpdate(sessionId);
        checkOwner(paymentOrder, userId);

        StripeGateway.StripeSessionStatus status = stripeGateway.fetchSessionStatus(sessionId);
        if (!status.paid()) {
            throw new PaymentVerificationException("Payment is not completed yet");
        }

        return completePayment(paymentOrder, status.paymentIntentId());
    }

    @Transactional
    public void markPaymentFailed(String gatewayOrderId, String reason) {
        paymentOrderRepository.findByGatewayOrderIdForUpdate(gatewayOrderId).ifPresent(order -> {
            if (order.getStatus() == PaymentStatus.CREATED) {
                order.setStatus(PaymentStatus.FAILED);
                order.setFailureReason(reason);
                log.info("Payment order {} marked FAILED: {}", order.getId(), reason);
            }
        });
    }

    /**
     * Used by webhooks: the gateway already confirmed the payment (and the
     * webhook signature was checked), so we only need to credit once.
     */
    @Transactional
    public void completeFromWebhook(String gatewayOrderId, String gatewayPaymentId) {
        paymentOrderRepository.findByGatewayOrderIdForUpdate(gatewayOrderId)
                .ifPresentOrElse(
                        order -> completePayment(order, gatewayPaymentId),
                        () -> log.warn("Webhook for unknown order {}", gatewayOrderId));
    }

    private PaymentResultResponse completePayment(PaymentOrder paymentOrder, String gatewayPaymentId) {
        Long userId = paymentOrder.getUser().getId();

        if (paymentOrder.isCompleted()) {
            log.info("Payment order {} already completed, skipping credit", paymentOrder.getId());
            return toResult(paymentOrder, walletService.getWallet(userId).balance());
        }

        paymentOrder.setStatus(PaymentStatus.SUCCESS);
        paymentOrder.setGatewayPaymentId(gatewayPaymentId);
        paymentOrder.setFailureReason(null);

        Wallet wallet = walletService.creditTopUp(userId, paymentOrder.getAmount(),
                paymentOrder.getGateway(), gatewayPaymentId);

        log.info("Wallet of user {} credited {} (paymentOrder {})", userId, paymentOrder.getAmount(),
                paymentOrder.getId());
        return toResult(paymentOrder, wallet.getBalance());
    }

    private PaymentOrder findOrderForUpdate(String gatewayOrderId) {
        return paymentOrderRepository.findByGatewayOrderIdForUpdate(gatewayOrderId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment order not found"));
    }

    private void checkOwner(PaymentOrder paymentOrder, Long userId) {
        if (!paymentOrder.getUser().getId().equals(userId)) {
            throw new ResourceNotFoundException("Payment order not found");
        }
    }

    private void validateTopUpAmount(BigDecimal amount) {
        if (amount.compareTo(walletProperties.minTopup()) < 0 || amount.compareTo(walletProperties.maxTopup()) > 0) {
            throw new InvalidRequestException("Top-up amount must be between "
                    + walletProperties.minTopup() + " and " + walletProperties.maxTopup());
        }
    }

    private static PaymentResultResponse toResult(PaymentOrder order, BigDecimal balance) {
        return new PaymentResultResponse(order.getId(), order.getStatus(), order.getAmount(),
                order.getGatewayPaymentId(), balance);
    }
}
