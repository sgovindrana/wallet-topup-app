import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { environment } from '../../../environments/environment';
import { BillType, Page, Transaction, User, Wallet } from '../models/wallet.models';

@Injectable({ providedIn: 'root' })
export class WalletService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = environment.apiUrl;

  getUsers(): Observable<User[]> {
    return this.http.get<User[]>(`${this.baseUrl}/users`);
  }

  getWallet(): Observable<Wallet> {
    return this.http.get<Wallet>(`${this.baseUrl}/wallet`);
  }

  getTransactions(page = 0, size = 10): Observable<Page<Transaction>> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<Page<Transaction>>(`${this.baseUrl}/wallet/transactions`, { params });
  }

  transfer(receiverEmail: string, amount: number, note?: string): Observable<Wallet> {
    return this.http.post<Wallet>(`${this.baseUrl}/wallet/transfer`, { receiverEmail, amount, note });
  }

  payBill(billType: BillType, accountNumber: string, amount: number): Observable<Wallet> {
    return this.http.post<Wallet>(`${this.baseUrl}/wallet/pay-bill`, { billType, accountNumber, amount });
  }
}
