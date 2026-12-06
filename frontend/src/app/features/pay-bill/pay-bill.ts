import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';

import { BillType, Wallet } from '../../core/models/wallet.models';
import { WalletService } from '../../core/services/wallet.service';
import { errorMessage } from '../../core/utils/error-message';

@Component({
  selector: 'app-pay-bill',
  imports: [ReactiveFormsModule, CurrencyPipe, RouterLink],
  templateUrl: './pay-bill.html',
})
export class PayBill implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly walletService = inject(WalletService);

  protected readonly billTypes: { value: BillType; label: string; hint: string }[] = [
    { value: 'MOBILE_RECHARGE', label: 'Mobile recharge', hint: 'Mobile number' },
    { value: 'ELECTRICITY', label: 'Electricity', hint: 'Consumer number' },
    { value: 'DTH', label: 'DTH', hint: 'Subscriber ID' },
    { value: 'BROADBAND', label: 'Broadband', hint: 'Account number' },
  ];

  protected readonly wallet = signal<Wallet | null>(null);
  protected readonly loading = signal(false);
  protected readonly error = signal('');
  protected readonly success = signal('');

  protected readonly form = this.fb.nonNullable.group({
    billType: ['MOBILE_RECHARGE' as BillType, Validators.required],
    accountNumber: ['', [Validators.required, Validators.maxLength(30)]],
    amount: [0, [Validators.required, Validators.min(1)]],
  });

  ngOnInit(): void {
    this.walletService.getWallet().subscribe((wallet) => this.wallet.set(wallet));
  }

  get accountHint(): string {
    return this.billTypes.find((b) => b.value === this.form.controls.billType.value)?.hint ?? 'Account number';
  }

  pay(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const { billType, accountNumber, amount } = this.form.getRawValue();
    this.loading.set(true);
    this.error.set('');
    this.success.set('');

    this.walletService.payBill(billType, accountNumber, amount).subscribe({
      next: (wallet) => {
        this.loading.set(false);
        this.wallet.set(wallet);
        this.success.set('Bill paid from wallet');
        this.form.reset({ billType, accountNumber: '', amount: 0 });
      },
      error: (err) => {
        this.loading.set(false);
        this.error.set(errorMessage(err));
      },
    });
  }
}
