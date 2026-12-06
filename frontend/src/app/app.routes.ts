import { Routes } from '@angular/router';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
  {
    path: 'dashboard',
    loadComponent: () => import('./features/dashboard/dashboard').then((m) => m.Dashboard),
  },
  {
    path: 'add-money',
    loadComponent: () => import('./features/add-money/add-money').then((m) => m.AddMoney),
  },
  {
    path: 'payment/stripe/success',
    loadComponent: () => import('./features/stripe-success/stripe-success').then((m) => m.StripeSuccess),
  },
  {
    path: 'send-money',
    loadComponent: () => import('./features/send-money/send-money').then((m) => m.SendMoney),
  },
  {
    path: 'pay-bill',
    loadComponent: () => import('./features/pay-bill/pay-bill').then((m) => m.PayBill),
  },
  {
    path: 'transactions',
    loadComponent: () => import('./features/transactions/transactions').then((m) => m.Transactions),
  },
  { path: '**', redirectTo: 'dashboard' },
];
