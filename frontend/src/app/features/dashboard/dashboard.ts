import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { DatePipe } from '@angular/common';
import { AuthService } from '../../core/auth.service';
import { TicketService } from '../../core/ticket.service';
import { Ticket, TICKET_STATUS_LABEL, TicketStatus } from '../../core/models';

/** Landing page: a count per status, and the most recent tickets. */
@Component({
  selector: 'app-dashboard',
  imports: [RouterLink, DatePipe],
  template: `
    <header class="page-head">
      <div>
        <h1>Olá, {{ auth.user()?.username }}</h1>
        <p class="muted">
          {{
            auth.isAdmin()
              ? 'Visão geral de todos os tickets.'
              : 'Acompanhe seus tickets de suporte.'
          }}
        </p>
      </div>
      @if (!auth.isAdmin()) {
        <a class="btn btn-primary" routerLink="/tickets/new">Abrir ticket</a>
      }
    </header>

    @if (error()) {
      <div class="alert alert-error">{{ error() }}</div>
    }

    <section class="stats">
      @for (s of statuses; track s) {
        <a class="card stat" [routerLink]="['/tickets']" [queryParams]="{ status: s }">
          <span class="stat-value">{{ countOf(s) }}</span>
          <span class="badge" [class]="'badge-' + s">{{ label(s) }}</span>
        </a>
      }
    </section>

    <section class="recent">
      <h2>Mais recentes</h2>

      @if (loading()) {
        <p class="muted">Carregando…</p>
      } @else if (recent().length === 0) {
        <div class="card empty">
          <p>Nenhum ticket por aqui ainda.</p>
          @if (!auth.isAdmin()) {
            <a class="btn btn-primary" routerLink="/tickets/new">Abrir o primeiro</a>
          }
        </div>
      } @else {
        <ul class="list">
          @for (t of recent(); track t.id) {
            <li class="card row">
              <a [routerLink]="['/tickets', t.id]" class="row-main">
                <strong>{{ t.subject }}</strong>
                <span class="muted">
                  {{ t.createdByUsername }} · {{ t.createdAt | date: 'dd/MM/yyyy HH:mm' }}
                </span>
              </a>
              <span class="badge" [class]="'badge-' + t.status">{{ label(t.status) }}</span>
            </li>
          }
        </ul>
      }
    </section>
  `,
  styles: `
    .page-head {
      display: flex;
      align-items: flex-start;
      justify-content: space-between;
      gap: 1rem;
      flex-wrap: wrap;
      margin-bottom: 1.5rem;
    }
    .page-head p {
      margin: 0;
    }
    .stats {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(9rem, 1fr));
      gap: 0.85rem;
      margin-bottom: 2rem;
    }
    .stat {
      display: flex;
      flex-direction: column;
      gap: 0.5rem;
      align-items: flex-start;
      text-decoration: none;
      color: inherit;
      transition: box-shadow 0.15s ease;
    }
    .stat:hover {
      box-shadow: var(--shadow-md);
    }
    .stat-value {
      font-size: 1.9rem;
      font-weight: 700;
      color: var(--navy-900);
      line-height: 1;
    }
    .list {
      list-style: none;
      margin: 0;
      padding: 0;
      display: flex;
      flex-direction: column;
      gap: 0.6rem;
    }
    .row {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 1rem;
      padding: 0.9rem 1.1rem;
    }
    .row-main {
      display: flex;
      flex-direction: column;
      text-decoration: none;
      color: inherit;
      min-width: 0;
    }
    .row-main strong {
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
    .row-main:hover strong {
      color: var(--orange-600);
    }
  `,
})
export class Dashboard {
  readonly auth = inject(AuthService);
  private readonly tickets = inject(TicketService);

  readonly statuses: TicketStatus[] = ['OPEN', 'IN_PROGRESS', 'CLOSED', 'CANCELLED'];

  private readonly all = signal<Ticket[]>([]);
  readonly loading = signal(true);
  readonly error = signal('');

  readonly recent = computed(() => this.all().slice(0, 5));

  constructor() {
    this.tickets.list().subscribe({
      next: (list) => {
        this.all.set(list);
        this.loading.set(false);
      },
      error: () => {
        this.error.set('Não foi possível carregar os tickets.');
        this.loading.set(false);
      },
    });
  }

  countOf(status: TicketStatus): number {
    return this.all().filter((t) => t.status === status).length;
  }

  label(status: TicketStatus): string {
    return TICKET_STATUS_LABEL[status];
  }
}
