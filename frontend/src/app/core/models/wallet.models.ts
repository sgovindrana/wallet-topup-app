export type PaymentGateway = 'RAZORPAY' | 'STRIPE';
export type PaymentStatus = 'CREATED' | 'SUCCESS' | 'FAILED';
export type TransactionType = 'CREDIT' | 'DEBIT';
export type BillType = 'MOBILE_RECHARGE' | 'ELECTRICITY' | 'DTH' | 'BROADBAND';

export interface User {
  id: number;
  name: string;
  email: string;
}

export interface Wallet {
  walletId: number;
  userId: number;
  userName: string;
  email: string;
  balance: number;
}

export interface Transaction {
  id: number;
  type: TransactionType;
  category: 'TOP_UP' | 'TRANSFER_IN' | 'TRANSFER_OUT' | 'BILL_PAYMENT';
  amount: number;
  balanceAfter: number;
  description: string;
  gateway?: PaymentGateway;
  referenceId?: string;
  createdAt: string;
}

export interface Page<T> {
  content: T[];
  page: {
    size: number;
    number: number;
    totalElements: number;
    totalPages: number;
  };
}

export interface PaymentOrder {
  paymentOrderId: number;
  gateway: PaymentGateway;
  gatewayOrderId: string;
  amount: number;
  amountInPaise: number;
  currency: string;
  keyId?: string;
  checkoutUrl?: string;
}

export interface PaymentResult {
  paymentOrderId: number;
  status: PaymentStatus;
  amount: number;
  gatewayPaymentId: string;
  walletBalance: number;
}

export interface ApiError {
  status: number;
  message: string;
  fieldErrors?: Record<string, string>;
}
