import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';

import { Transaction, Wallet } from '../../core/models/wallet.models';
import { WalletService } from '../../core/services/wallet.service';
import { errorMessage } from '../../core/utils/error-message';
import { TransactionList } from '../../shared/transaction-list/transaction-list';

@Component({
  selector: 'app-dashboard',
  imports: [CurrencyPipe, RouterLink, TransactionList],
  templateUrl: './dashboard.html',
})
export class Dashboard implements OnInit {
  private readonly walletService = inject(WalletService);

  protected readonly wallet = signal<Wallet | null>(null);
  protected readonly recent = signal<Transaction[]>([]);
  protected readonly error = signal('');

  ngOnInit(): void {
    this.walletService.getWallet().subscribe({
      next: (wallet) => this.wallet.set(wallet),
      error: (err) => this.error.set(errorMessage(err)),
    });
    this.walletService.getTransactions(0, 5).subscribe({
      next: (page) => this.recent.set(page.content),
    });
  }
}
