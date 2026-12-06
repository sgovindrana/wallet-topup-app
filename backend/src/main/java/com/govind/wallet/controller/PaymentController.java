package com.govind.wallet.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.govind.wallet.dto.request.CreatePaymentOrderRequest;
import com.govind.wallet.dto.request.RazorpayVerifyRequest;
import com.govind.wallet.dto.request.StripeConfirmRequest;
import com.govind.wallet.dto.response.PaymentOrderResponse;
import com.govind.wallet.dto.response.PaymentResultResponse;
import com.govind.wallet.service.PaymentService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentOrderResponse createOrder(@RequestHeader(ApiHeaders.USER_ID) Long userId,
            @Valid @RequestBody CreatePaymentOrderRequest request) {
        return paymentService.createOrder(userId, request);
    }

    @PostMapping("/razorpay/verify")
    public PaymentResultResponse verifyRazorpay(@RequestHeader(ApiHeaders.USER_ID) Long userId,
            @Valid @RequestBody RazorpayVerifyRequest request) {
        return paymentService.verifyRazorpayPayment(userId, request);
    }

    @PostMapping("/stripe/confirm")
    public PaymentResultResponse confirmStripe(@RequestHeader(ApiHeaders.USER_ID) Long userId,
            @Valid @RequestBody StripeConfirmRequest request) {
        return paymentService.confirmStripePayment(userId, request.sessionId());
    }
}
