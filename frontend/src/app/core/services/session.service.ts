import { Injectable, signal } from '@angular/core';

const STORAGE_KEY = 'wallet.userId';

/**
 * Keeps the selected demo user. There is no login in this project,
 * the navbar dropdown switches between seeded users.
 */
@Injectable({ providedIn: 'root' })
export class SessionService {
  readonly userId = signal<number>(this.readStoredUser());

  switchUser(id: number): void {
    this.userId.set(id);
    try {
      localStorage.setItem(STORAGE_KEY, String(id));
    } catch {
      // storage not available, keep it in memory only
    }
  }

  private readStoredUser(): number {
    try {
      const stored = Number(localStorage.getItem(STORAGE_KEY));
      return stored > 0 ? stored : 1;
    } catch {
      return 1;
    }
  }
}
