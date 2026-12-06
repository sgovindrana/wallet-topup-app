package com.govind.wallet.controller;

import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.govind.wallet.dto.request.BillPaymentRequest;
import com.govind.wallet.dto.request.TransferRequest;
import com.govind.wallet.dto.response.TransactionResponse;
import com.govind.wallet.dto.response.WalletResponse;
import com.govind.wallet.service.WalletService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/wallet")
@RequiredArgsConstructor
public class WalletController {

    private final WalletService walletService;

    @GetMapping
    public WalletResponse getWallet(@RequestHeader(ApiHeaders.USER_ID) Long userId) {
        return walletService.getWallet(userId);
    }

    @GetMapping("/transactions")
    public Page<TransactionResponse> getTransactions(@RequestHeader(ApiHeaders.USER_ID) Long userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return walletService.getTransactions(userId, page, size);
    }

    @PostMapping("/transfer")
    public WalletResponse transfer(@RequestHeader(ApiHeaders.USER_ID) Long userId,
            @Valid @RequestBody TransferRequest request) {
        return walletService.transfer(userId, request);
    }

    @PostMapping("/pay-bill")
    public WalletResponse payBill(@RequestHeader(ApiHeaders.USER_ID) Long userId,
            @Valid @RequestBody BillPaymentRequest request) {
        return walletService.payBill(userId, request);
    }
}
