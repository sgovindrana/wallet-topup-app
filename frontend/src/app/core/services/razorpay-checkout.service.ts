import { Injectable, NgZone, inject } from '@angular/core';

import { PaymentOrder } from '../models/wallet.models';
import { RazorpaySuccess } from './payment.service';

declare const Razorpay: any;

export interface CheckoutCallbacks {
  onSuccess: (response: RazorpaySuccess) => void;
  onDismiss: () => void;
  onFailure: (reason: string) => void;
}

/**
 * Small wrapper around Razorpay's checkout.js (loaded in index.html).
 * Callbacks come from outside Angular, so they are run inside the zone.
 */
@Injectable({ providedIn: 'root' })
export class RazorpayCheckoutService {
  private readonly zone = inject(NgZone);

  open(order: PaymentOrder, userName: string, email: string, callbacks: CheckoutCallbacks): void {
    if (typeof Razorpay === 'undefined') {
      callbacks.onFailure('Razorpay checkout could not be loaded. Check your internet connection.');
      return;
    }

    const checkout = new Razorpay({
      key: order.keyId,
      amount: order.amountInPaise,
      currency: order.currency,
      order_id: order.gatewayOrderId,
      name: 'MyWallet',
      description: 'Add money to wallet',
      prefill: { name: userName, email },
      theme: { color: '#0d6efd' },
      handler: (response: RazorpaySuccess) => this.zone.run(() => callbacks.onSuccess(response)),
      modal: {
        ondismiss: () => this.zone.run(() => callbacks.onDismiss()),
      },
    });

    checkout.on('payment.failed', (response: any) =>
      this.zone.run(() => callbacks.onFailure(response?.error?.description ?? 'Payment failed')),
    );
    checkout.open();
  }
}
