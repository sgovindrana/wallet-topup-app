import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, inject, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';

import { PaymentResult } from '../../core/models/wallet.models';
import { PaymentService } from '../../core/services/payment.service';
import { errorMessage } from '../../core/utils/error-message';

/**
 * Stripe redirects here after payment with ?session_id=...
 * We don't trust the redirect, the backend checks the session with Stripe.
 */
@Component({
  selector: 'app-stripe-success',
  imports: [CurrencyPipe, RouterLink],
  template: `
    <div class="card p-4 text-center">
      @if (result(); as r) {
        <div class="text-success fs-1">&#10003;</div>
        <h5>{{ r.amount | currency: 'INR' }} added to your wallet</h5>
        <p class="text-muted small">New balance: {{ r.walletBalance | currency: 'INR' }}</p>
        <a routerLink="/dashboard" class="btn btn-primary">Back to home</a>
      } @else if (error()) {
        <div class="alert alert-danger">{{ error() }}</div>
        <a routerLink="/add-money" class="btn btn-outline-secondary">Try again</a>
      } @else {
        <div class="spinner-border text-primary mx-auto mb-2"></div>
        <p class="mb-0">Verifying your payment...</p>
      }
    </div>
  `,
})
export class StripeSuccess implements OnInit {
  private readonly paymentService = inject(PaymentService);

  readonly sessionId = input<string | undefined>(undefined, { alias: 'session_id' });

  protected readonly result = signal<PaymentResult | null>(null);
  protected readonly error = signal('');

  ngOnInit(): void {
    const sessionId = this.sessionId();
    if (!sessionId) {
      this.error.set('Missing payment session');
      return;
    }
    this.paymentService.confirmStripe(sessionId).subscribe({
      next: (result) => this.result.set(result),
      error: (err) => this.error.set(errorMessage(err)),
    });
  }
}
