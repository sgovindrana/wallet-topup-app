import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, inject, input, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';

import { PaymentGateway, PaymentOrder, PaymentResult, Wallet } from '../../core/models/wallet.models';
import { PaymentService } from '../../core/services/payment.service';
import { RazorpayCheckoutService } from '../../core/services/razorpay-checkout.service';
import { WalletService } from '../../core/services/wallet.service';
import { errorMessage } from '../../core/utils/error-message';

const MIN_TOPUP = 100;
const MAX_TOPUP = 100000;

@Component({
  selector: 'app-add-money',
  imports: [ReactiveFormsModule, CurrencyPipe, RouterLink],
  templateUrl: './add-money.html',
})
export class AddMoney implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly paymentService = inject(PaymentService);
  private readonly walletService = inject(WalletService);
  private readonly razorpayCheckout = inject(RazorpayCheckoutService);

  /** set by Stripe when the user cancels on the checkout page */
  readonly cancelled = input<string>();

  protected readonly quickAmounts = [500, 1000, 2000];
  protected readonly minTopup = MIN_TOPUP;
  protected readonly maxTopup = MAX_TOPUP;

  protected readonly loading = signal(false);
  protected readonly error = signal('');
  protected readonly info = signal('');
  protected readonly result = signal<PaymentResult | null>(null);
  private wallet: Wallet | null = null;

  protected readonly form = this.fb.nonNullable.group({
    amount: [500, [Validators.required, Validators.min(MIN_TOPUP), Validators.max(MAX_TOPUP)]],
    gateway: ['RAZORPAY' as PaymentGateway, Validators.required],
  });

  ngOnInit(): void {
    if (this.cancelled()) {
      this.info.set('Payment was cancelled. No money was deducted.');
    }
    this.walletService.getWallet().subscribe((wallet) => (this.wallet = wallet));
  }

  setAmount(amount: number): void {
    this.form.controls.amount.setValue(amount);
  }

  selectGateway(gateway: PaymentGateway): void {
    this.form.controls.gateway.setValue(gateway);
  }

  pay(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const { amount, gateway } = this.form.getRawValue();
    this.loading.set(true);
    this.error.set('');
    this.info.set('');

    this.paymentService.createOrder(amount, gateway).subscribe({
      next: (order) => (gateway === 'RAZORPAY' ? this.openRazorpay(order) : this.redirectToStripe(order)),
      error: (err) => this.fail(errorMessage(err)),
    });
  }

  private openRazorpay(order: PaymentOrder): void {
    this.razorpayCheckout.open(order, this.wallet?.userName ?? '', this.wallet?.email ?? '', {
      onSuccess: (response) => {
        this.info.set('Verifying your payment...');
        this.paymentService.verifyRazorpay(response).subscribe({
          next: (result) => {
            this.loading.set(false);
            this.info.set('');
            this.result.set(result);
          },
          error: (err) => this.fail(errorMessage(err)),
        });
      },
      onDismiss: () => {
        this.loading.set(false);
        this.info.set('Payment window closed. No money was deducted.');
      },
      onFailure: (reason) => this.fail(reason),
    });
  }

  private redirectToStripe(order: PaymentOrder): void {
    if (!order.checkoutUrl) {
      this.fail('Stripe checkout URL missing');
      return;
    }
    // user comes back to /payment/stripe/success after paying
    window.location.href = order.checkoutUrl;
  }

  private fail(message: string): void {
    this.loading.set(false);
    this.info.set('');
    this.error.set(message);
  }
}
