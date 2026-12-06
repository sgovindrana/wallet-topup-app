package com.govind.wallet.service;

import java.math.BigDecimal;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.govind.wallet.dto.request.BillPaymentRequest;
import com.govind.wallet.dto.request.TransferRequest;
import com.govind.wallet.dto.response.TransactionResponse;
import com.govind.wallet.dto.response.WalletResponse;
import com.govind.wallet.entity.User;
import com.govind.wallet.entity.Wallet;
import com.govind.wallet.entity.WalletTransaction;
import com.govind.wallet.enums.PaymentGatewayType;
import com.govind.wallet.enums.TransactionCategory;
import com.govind.wallet.enums.TransactionType;
import com.govind.wallet.exception.InsufficientBalanceException;
import com.govind.wallet.exception.InvalidRequestException;
import com.govind.wallet.exception.ResourceNotFoundException;
import com.govind.wallet.repository.UserRepository;
import com.govind.wallet.repository.WalletRepository;
import com.govind.wallet.repository.WalletTransactionRepository;
import com.govind.wallet.util.MoneyUtils;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class WalletService {

    private final WalletRepository walletRepository;
    private final WalletTransactionRepository transactionRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public WalletResponse getWallet(Long userId) {
        Wallet wallet = findWallet(userId);
        User user = wallet.getUser();
        return new WalletResponse(wallet.getId(), user.getId(), user.getName(), user.getEmail(), wallet.getBalance());
    }

    @Transactional(readOnly = true)
    public Page<TransactionResponse> getTransactions(Long userId, int page, int size) {
        Wallet wallet = findWallet(userId);
        return transactionRepository
                .findByWalletIdOrderByCreatedAtDescIdDesc(wallet.getId(), PageRequest.of(page, Math.min(size, 50)))
                .map(TransactionResponse::from);
    }

    /**
     * Called only after a payment is verified. Must run inside the caller's transaction.
     */
    @Transactional
    public Wallet creditTopUp(Long userId, BigDecimal amount, PaymentGatewayType gateway, String referenceId) {
        Wallet wallet = findWalletForUpdate(userId);
        wallet.credit(amount);
        saveEntry(wallet, TransactionType.CREDIT, TransactionCategory.TOP_UP, amount,
                "Added via " + displayName(gateway), gateway, referenceId);
        return wallet;
    }

    @Transactional
    public WalletResponse transfer(Long senderId, TransferRequest request) {
        BigDecimal amount = MoneyUtils.normalize(request.amount());
        User receiver = userRepository.findByEmail(request.receiverEmail().trim().toLowerCase())
                .orElseThrow(() -> new ResourceNotFoundException("No wallet found for " + request.receiverEmail()));

        if (receiver.getId().equals(senderId)) {
            throw new InvalidRequestException("You can't send money to your own wallet");
        }

        // always lock in the same order (lower user id first) to avoid deadlocks
        Wallet sender;
        Wallet target;
        if (senderId < receiver.getId()) {
            sender = findWalletForUpdate(senderId);
            target = findWalletForUpdate(receiver.getId());
        } else {
            target = findWalletForUpdate(receiver.getId());
            sender = findWalletForUpdate(senderId);
        }

        if (!sender.hasBalance(amount)) {
            throw new InsufficientBalanceException();
        }

        sender.debit(amount);
        target.credit(amount);

        String note = request.note() == null || request.note().isBlank() ? "" : " - " + request.note().trim();
        saveEntry(sender, TransactionType.DEBIT, TransactionCategory.TRANSFER_OUT, amount,
                "Sent to " + receiver.getName() + note, null, null);
        saveEntry(target, TransactionType.CREDIT, TransactionCategory.TRANSFER_IN, amount,
                "Received from " + sender.getUser().getName() + note, null, null);

        log.info("Transfer of {} from user {} to user {}", amount, senderId, receiver.getId());
        return getWallet(senderId);
    }

    @Transactional
    public WalletResponse payBill(Long userId, BillPaymentRequest request) {
        BigDecimal amount = MoneyUtils.normalize(request.amount());
        Wallet wallet = findWalletForUpdate(userId);

        if (!wallet.hasBalance(amount)) {
            throw new InsufficientBalanceException();
        }

        wallet.debit(amount);
        // demo biller: no real recharge happens, we only record the payment
        saveEntry(wallet, TransactionType.DEBIT, TransactionCategory.BILL_PAYMENT, amount,
                request.billType().getLabel() + " - " + maskAccount(request.accountNumber()), null, null);

        return getWallet(userId);
    }

    private void saveEntry(Wallet wallet, TransactionType type, TransactionCategory category, BigDecimal amount,
            String description, PaymentGatewayType gateway, String referenceId) {
        transactionRepository.save(WalletTransaction.builder()
                .wallet(wallet)
                .type(type)
                .category(category)
                .amount(amount)
                .balanceAfter(wallet.getBalance())
                .description(description)
                .gateway(gateway)
                .referenceId(referenceId)
                .build());
    }

    private Wallet findWallet(Long userId) {
        return walletRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet not found for user " + userId));
    }

    private Wallet findWalletForUpdate(Long userId) {
        return walletRepository.findByUserIdForUpdate(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet not found for user " + userId));
    }

    private static String maskAccount(String account) {
        String value = account.trim();
        if (value.length() <= 4) {
            return value;
        }
        return "XXXX" + value.substring(value.length() - 4);
    }

    private static String displayName(PaymentGatewayType gateway) {
        return gateway == PaymentGatewayType.RAZORPAY ? "Razorpay" : "Stripe";
    }
}
