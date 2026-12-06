import { Component, OnInit, inject, signal } from '@angular/core';

import { Transaction } from '../../core/models/wallet.models';
import { WalletService } from '../../core/services/wallet.service';
import { errorMessage } from '../../core/utils/error-message';
import { TransactionList } from '../../shared/transaction-list/transaction-list';

const PAGE_SIZE = 10;

@Component({
  selector: 'app-transactions',
  imports: [TransactionList],
  template: `
    <div class="card p-4">
      <h5 class="mb-3">Transaction history</h5>

      @if (error()) {
        <div class="alert alert-danger py-2">{{ error() }}</div>
      }

      <app-transaction-list [transactions]="transactions()" />

      @if (totalPages() > 1) {
        <div class="d-flex justify-content-between align-items-center mt-3">
          <button class="btn btn-sm btn-outline-secondary" [disabled]="page() === 0" (click)="load(page() - 1)">
            Previous
          </button>
          <small class="text-muted">Page {{ page() + 1 }} of {{ totalPages() }}</small>
          <button class="btn btn-sm btn-outline-secondary" [disabled]="page() + 1 >= totalPages()" (click)="load(page() + 1)">
            Next
          </button>
        </div>
      }
    </div>
  `,
})
export class Transactions implements OnInit {
  private readonly walletService = inject(WalletService);

  protected readonly transactions = signal<Transaction[]>([]);
  protected readonly page = signal(0);
  protected readonly totalPages = signal(0);
  protected readonly error = signal('');

  ngOnInit(): void {
    this.load(0);
  }

  load(page: number): void {
    this.walletService.getTransactions(page, PAGE_SIZE).subscribe({
      next: (result) => {
        this.transactions.set(result.content);
        this.page.set(result.page.number);
        this.totalPages.set(result.page.totalPages);
      },
      error: (err) => this.error.set(errorMessage(err)),
    });
  }
}
