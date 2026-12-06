import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, input } from '@angular/core';

import { Transaction } from '../../core/models/wallet.models';

@Component({
  selector: 'app-transaction-list',
  imports: [CurrencyPipe, DatePipe],
  template: `
    @if (transactions().length === 0) {
      <p class="text-muted small mb-0">No transactions yet. Add money to get started.</p>
    } @else {
      <ul class="list-group list-group-flush">
        @for (txn of transactions(); track txn.id) {
          <li class="list-group-item d-flex justify-content-between align-items-center px-0">
            <div>
              <div>{{ txn.description }}</div>
              <small class="text-muted">{{ txn.createdAt | date: 'dd MMM, hh:mm a' }}</small>
            </div>
            <span class="fw-semibold" [class.text-success]="txn.type === 'CREDIT'" [class.text-danger]="txn.type === 'DEBIT'">
              {{ txn.type === 'CREDIT' ? '+' : '-' }} {{ txn.amount | currency: 'INR' }}
            </span>
          </li>
        }
      </ul>
    }
  `,
})
export class TransactionList {
  readonly transactions = input.required<Transaction[]>();
}
