import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';

import { User, Wallet } from '../../core/models/wallet.models';
import { SessionService } from '../../core/services/session.service';
import { WalletService } from '../../core/services/wallet.service';
import { errorMessage } from '../../core/utils/error-message';

@Component({
  selector: 'app-send-money',
  imports: [ReactiveFormsModule, CurrencyPipe, RouterLink],
  templateUrl: './send-money.html',
})
export class SendMoney implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly walletService = inject(WalletService);
  private readonly session = inject(SessionService);

  protected readonly wallet = signal<Wallet | null>(null);
  protected readonly contacts = signal<User[]>([]);
  protected readonly loading = signal(false);
  protected readonly error = signal('');
  protected readonly success = signal('');

  protected readonly form = this.fb.nonNullable.group({
    receiverEmail: ['', [Validators.required, Validators.email]],
    amount: [0, [Validators.required, Validators.min(1)]],
    note: ['', Validators.maxLength(100)],
  });

  ngOnInit(): void {
    this.walletService.getWallet().subscribe((wallet) => this.wallet.set(wallet));
    this.walletService
      .getUsers()
      .subscribe((users) => this.contacts.set(users.filter((u) => u.id !== this.session.userId())));
  }

  pickContact(email: string): void {
    this.form.controls.receiverEmail.setValue(email);
  }

  send(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const { receiverEmail, amount, note } = this.form.getRawValue();
    this.loading.set(true);
    this.error.set('');
    this.success.set('');

    this.walletService.transfer(receiverEmail, amount, note).subscribe({
      next: (wallet) => {
        this.loading.set(false);
        this.wallet.set(wallet);
        this.success.set(`Sent successfully to ${receiverEmail}`);
        this.form.reset({ receiverEmail: '', amount: 0, note: '' });
      },
      error: (err) => {
        this.loading.set(false);
        this.error.set(errorMessage(err));
      },
    });
  }
}
