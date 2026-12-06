package com.govind.wallet.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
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

import com.govind.wallet.dto.request.BillPaymentRequest;
import com.govind.wallet.dto.request.TransferRequest;
import com.govind.wallet.entity.User;
import com.govind.wallet.entity.Wallet;
import com.govind.wallet.enums.BillType;
import com.govind.wallet.exception.InsufficientBalanceException;
import com.govind.wallet.exception.InvalidRequestException;
import com.govind.wallet.repository.UserRepository;
import com.govind.wallet.repository.WalletRepository;
import com.govind.wallet.repository.WalletTransactionRepository;

@ExtendWith(MockitoExtension.class)
class WalletServiceTest {

    @Mock
    private WalletRepository walletRepository;
    @Mock
    private WalletTransactionRepository transactionRepository;
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private WalletService walletService;

    private User govind;
    private User rahul;
    private Wallet govindWallet;
    private Wallet rahulWallet;

    @BeforeEach
    void setUp() {
        govind = new User("Govind", "govind@mywallet.com");
        govind.setId(1L);
        rahul = new User("Rahul", "rahul@mywallet.com");
        rahul.setId(2L);

        govindWallet = new Wallet(govind);
        govindWallet.credit(new BigDecimal("1000.00"));
        rahulWallet = new Wallet(rahul);
    }

    @Test
    void transfer_movesMoneyBetweenWallets() {
        when(userRepository.findByEmail("rahul@mywallet.com")).thenReturn(Optional.of(rahul));
        when(walletRepository.findByUserIdForUpdate(1L)).thenReturn(Optional.of(govindWallet));
        when(walletRepository.findByUserIdForUpdate(2L)).thenReturn(Optional.of(rahulWallet));
        when(walletRepository.findByUserId(1L)).thenReturn(Optional.of(govindWallet));

        walletService.transfer(1L, new TransferRequest("rahul@mywallet.com", new BigDecimal("200"), "lunch"));

        assertThat(govindWallet.getBalance()).isEqualByComparingTo("800.00");
        assertThat(rahulWallet.getBalance()).isEqualByComparingTo("200.00");
    }

    @Test
    void transfer_moreThanBalance_isRejected() {
        when(userRepository.findByEmail("rahul@mywallet.com")).thenReturn(Optional.of(rahul));
        when(walletRepository.findByUserIdForUpdate(1L)).thenReturn(Optional.of(govindWallet));
        when(walletRepository.findByUserIdForUpdate(2L)).thenReturn(Optional.of(rahulWallet));

        assertThatThrownBy(() -> walletService.transfer(1L,
                new TransferRequest("rahul@mywallet.com", new BigDecimal("5000"), null)))
                .isInstanceOf(InsufficientBalanceException.class);

        assertThat(govindWallet.getBalance()).isEqualByComparingTo("1000.00");
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void transfer_toSelf_isRejected() {
        when(userRepository.findByEmail("govind@mywallet.com")).thenReturn(Optional.of(govind));

        assertThatThrownBy(() -> walletService.transfer(1L,
                new TransferRequest("govind@mywallet.com", new BigDecimal("10"), null)))
                .isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void payBill_debitsWallet() {
        when(walletRepository.findByUserIdForUpdate(1L)).thenReturn(Optional.of(govindWallet));
        when(walletRepository.findByUserId(1L)).thenReturn(Optional.of(govindWallet));

        walletService.payBill(1L, new BillPaymentRequest(BillType.MOBILE_RECHARGE, "9876543210", new BigDecimal("299")));

        assertThat(govindWallet.getBalance()).isEqualByComparingTo("701.00");
    }
}
