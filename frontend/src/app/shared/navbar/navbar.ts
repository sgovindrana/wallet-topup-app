import { Component, OnInit, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterLinkActive } from '@angular/router';

import { User } from '../../core/models/wallet.models';
import { SessionService } from '../../core/services/session.service';
import { WalletService } from '../../core/services/wallet.service';

@Component({
  selector: 'app-navbar',
  imports: [RouterLink, RouterLinkActive],
  templateUrl: './navbar.html',
})
export class Navbar implements OnInit {
  private readonly walletService = inject(WalletService);
  private readonly router = inject(Router);
  protected readonly session = inject(SessionService);

  protected readonly users = signal<User[]>([]);

  ngOnInit(): void {
    this.walletService.getUsers().subscribe({
      next: (users) => this.users.set(users),
      error: () => this.users.set([]),
    });
  }

  onUserChange(event: Event): void {
    const id = Number((event.target as HTMLSelectElement).value);
    this.session.switchUser(id);
    // reload current page data for the selected user
    this.router.navigateByUrl('/', { skipLocationChange: true }).then(() => this.router.navigate(['/dashboard']));
  }
}
