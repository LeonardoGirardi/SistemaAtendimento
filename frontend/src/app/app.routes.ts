import { Routes } from '@angular/router';
import { adminGuard, authGuard, guestGuard } from './core/guards';

/**
 * Every screen has a URL now. The desktop ViewFactory swapped FXML scenes on a
 * single Stage, so nothing could be linked, bookmarked or reloaded.
 */
export const routes: Routes = [
  {
    path: 'login',
    canActivate: [guestGuard],
    loadComponent: () => import('./features/auth/login').then((m) => m.Login),
    title: 'Entrar · Central de Atendimento',
  },
  {
    path: 'register',
    canActivate: [guestGuard],
    loadComponent: () => import('./features/auth/register').then((m) => m.Register),
    title: 'Criar conta · Central de Atendimento',
  },
  {
    path: '',
    canActivate: [authGuard],
    loadComponent: () => import('./features/dashboard/shell').then((m) => m.Shell),
    children: [
      {
        path: 'dashboard',
        loadComponent: () => import('./features/dashboard/dashboard').then((m) => m.Dashboard),
        title: 'Painel · Central de Atendimento',
      },
      // Declared before 'tickets/:id' so "new" is not read as an id.
      {
        path: 'tickets/new',
        loadComponent: () => import('./features/tickets/new-ticket').then((m) => m.NewTicket),
        title: 'Novo ticket · Central de Atendimento',
      },
      {
        path: 'tickets/:id',
        loadComponent: () => import('./features/tickets/ticket-detail').then((m) => m.TicketDetail),
        title: 'Ticket · Central de Atendimento',
      },
      {
        path: 'tickets',
        loadComponent: () => import('./features/tickets/ticket-list').then((m) => m.TicketList),
        title: 'Tickets · Central de Atendimento',
      },
      {
        path: 'faq',
        loadComponent: () => import('./features/faq/faq').then((m) => m.FaqPage),
        title: 'FAQ · Central de Atendimento',
      },
      {
        path: 'clients',
        canActivate: [adminGuard],
        loadComponent: () => import('./features/clients/clients').then((m) => m.Clients),
        title: 'Clientes · Central de Atendimento',
      },
      {
        path: 'forbidden',
        loadComponent: () => import('./features/dashboard/forbidden').then((m) => m.Forbidden),
        title: 'Acesso negado',
      },
      { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
    ],
  },
  { path: '**', redirectTo: '' },
];
