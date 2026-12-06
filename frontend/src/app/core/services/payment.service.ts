import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { environment } from '../../../environments/environment';
import { PaymentGateway, PaymentOrder, PaymentResult } from '../models/wallet.models';

export interface RazorpaySuccess {
  razorpay_order_id: string;
  razorpay_payment_id: string;
  razorpay_signature: string;
}

@Injectable({ providedIn: 'root' })
export class PaymentService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/payments`;

  createOrder(amount: number, gateway: PaymentGateway): Observable<PaymentOrder> {
    return this.http.post<PaymentOrder>(`${this.baseUrl}/orders`, { amount, gateway });
  }

  verifyRazorpay(response: RazorpaySuccess): Observable<PaymentResult> {
    return this.http.post<PaymentResult>(`${this.baseUrl}/razorpay/verify`, {
      razorpayOrderId: response.razorpay_order_id,
      razorpayPaymentId: response.razorpay_payment_id,
      razorpaySignature: response.razorpay_signature,
    });
  }

  confirmStripe(sessionId: string): Observable<PaymentResult> {
    return this.http.post<PaymentResult>(`${this.baseUrl}/stripe/confirm`, { sessionId });
  }
}
