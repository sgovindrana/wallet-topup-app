package com.govind.wallet.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.govind.wallet.dto.request.RazorpayVerifyRequest;
import com.govind.wallet.dto.response.WalletResponse;
import com.govind.wallet.entity.PaymentOrder;
import com.govind.wallet.entity.User;
import com.govind.wallet.entity.Wallet;
import com.govind.wallet.enums.PaymentGatewayType;
import com.govind.wallet.enums.PaymentStatus;
import com.govind.wallet.exception.PaymentVerificationException;
import com.govind.wallet.gateway.RazorpayGateway;
import com.govind.wallet.repository.PaymentOrderRepository;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentOrderRepository paymentOrderRepository;
    @Mock
    private RazorpayGateway razorpayGateway;
    @Mock
    private WalletService walletService;

    @InjectMocks
    private PaymentService paymentService;

    private PaymentOrder order;
    private User user;

    @BeforeEach
    void setUp() {
        user = new User("Govind", "govind@mywallet.com");
        user.setId(1L);

        order = new PaymentOrder();
        order.setId(10L);
        order.setUser(user);
        order.setGateway(PaymentGatewayType.RAZORPAY);
        order.setGatewayOrderId("order_abc");
        order.setAmount(new BigDecimal("500.00"));
        order.setCurrency("INR");
    }

    @Test
    void verify_withValidSignature_creditsWallet() {
        Wallet wallet = new Wallet(user);
        wallet.credit(new BigDecimal("500.00"));

        when(paymentOrderRepository.findByGatewayOrderIdForUpdate("order_abc")).thenReturn(Optional.of(order));
        when(razorpayGateway.isPaymentSignatureValid("order_abc", "pay_1", "sig")).thenReturn(true);
        when(walletService.creditTopUp(eq(1L), any(), eq(PaymentGatewayType.RAZORPAY), eq("pay_1")))
                .thenReturn(wallet);

        var result = paymentService.verifyRazorpayPayment(1L, new RazorpayVerifyRequest("order_abc", "pay_1", "sig"));

        assertThat(result.status()).isEqualTo(PaymentStatus.SUCCESS);
        assertThat(result.walletBalance()).isEqualByComparingTo("500.00");
    }

    @Test
    void verify_withInvalidSignature_doesNotCredit() {
        when(paymentOrderRepository.findByGatewayOrderIdForUpdate("order_abc")).thenReturn(Optional.of(order));
        when(razorpayGateway.isPaymentSignatureValid(anyString(), anyString(), anyString())).thenReturn(false);

        assertThatThrownBy(() -> paymentService.verifyRazorpayPayment(1L,
                new RazorpayVerifyRequest("order_abc", "pay_1", "fake")))
                .isInstanceOf(PaymentVerificationException.class);

        verify(walletService, never()).creditTopUp(any(), any(), any(), any());
        assertThat(order.getStatus()).isEqualTo(PaymentStatus.CREATED);
    }

    @Test
    void webhookAfterVerify_creditsOnlyOnce() {
        when(paymentOrderRepository.findByGatewayOrderIdForUpdate("order_abc")).thenReturn(Optional.of(order));
        when(walletService.creditTopUp(any(), any(), any(), any())).thenReturn(new Wallet(user));
        when(walletService.getWallet(1L))
                .thenReturn(new WalletResponse(1L, 1L, "Govind", "govind@mywallet.com", new BigDecimal("500.00")));

        paymentService.completeFromWebhook("order_abc", "pay_1");
        paymentService.completeFromWebhook("order_abc", "pay_1");

        verify(walletService, times(1)).creditTopUp(any(), any(), any(), any());
        assertThat(order.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
    }
}
