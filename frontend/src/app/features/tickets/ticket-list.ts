import { Component, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { DatePipe } from '@angular/common';
import { AuthService } from '../../core/auth.service';
import { TicketService } from '../../core/ticket.service';
import { Ticket, TICKET_STATUS_LABEL, TicketStatus } from '../../core/models';
import { errorMessage } from '../../core/error-message';

type Tab = 'ALL' | 'ACTIVE' | 'DONE';

/**
 * One list with tabs, replacing the four separate desktop screens
 * (opened/closed × client/admin) that ViewFactory opened individually.
 */
@Component({
  selector: 'app-ticket-list',
  imports: [RouterLink, DatePipe],
  template: `
    <header class="page-head">
      <div>
        <h1>Tickets</h1>
        <p class="muted">
          {{ auth.isAdmin() ? 'Todos os tickets do sistema.' : 'Tickets que você abriu.' }}
        </p>
      </div>
      @if (!auth.isAdmin()) {
        <a class="btn btn-primary" routerLink="/tickets/new">Abrir ticket</a>
      }
    </header>

    <div class="tabs">
      <button
        class="tab"
        [class.active]="tab() === 'ACTIVE'"
        type="button"
        (click)="setTab('ACTIVE')"
      >
        Em aberto
      </button>
      <button class="tab" [class.active]="tab() === 'DONE'" type="button" (click)="setTab('DONE')">
        Encerrados
      </button>
      <button class="tab" [class.active]="tab() === 'ALL'" type="button" (click)="setTab('ALL')">
        Todos
      </button>
    </div>

    @if (error()) {
      <div class="alert alert-error">{{ error() }}</div>
    }

    @if (loading()) {
      <p class="muted">Carregando…</p>
    } @else if (visible().length === 0) {
      <div class="card empty">Nenhum ticket nesta aba.</div>
    } @else {
      <ul class="list">
        @for (t of visible(); track t.id) {
          <li class="card row">
            <a class="row-main" [routerLink]="['/tickets', t.id]">
              <strong>{{ t.subject }}</strong>
              <span class="desc muted">{{ t.description }}</span>
              <span class="muted">
                @if (auth.isAdmin()) {
                  {{ t.createdByUsername }} ·
                }
                {{ t.createdAt | date: 'dd/MM/yyyy HH:mm' }}
                @if (t.supportUsername) {
                  · atendente: {{ t.supportUsername }}
                }
              </span>
            </a>
            <span class="badge" [class]="'badge-' + t.status">{{ label(t.status) }}</span>
          </li>
        }
      </ul>
    }
  `,
  styles: `
    .page-head {
      display: flex;
      align-items: flex-start;
      justify-content: space-between;
      gap: 1rem;
      flex-wrap: wrap;
      margin-bottom: 1rem;
    }
    .page-head p {
      margin: 0;
    }
    .tabs {
      display: flex;
      gap: 0.3rem;
      border-bottom: 1px solid var(--grey-200);
      margin-bottom: 1.25rem;
    }
    .tab {
      background: none;
      border: none;
      border-bottom: 2px solid transparent;
      padding: 0.6rem 0.9rem;
      font: inherit;
      font-weight: 600;
      color: var(--grey-600);
      cursor: pointer;
    }
    .tab:hover {
      color: var(--navy-900);
    }
    .tab.active {
      color: var(--navy-900);
      border-bottom-color: var(--orange-500);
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
      align-items: flex-start;
      justify-content: space-between;
      gap: 1rem;
      padding: 1rem 1.1rem;
    }
    .row-main {
      display: flex;
      flex-direction: column;
      gap: 0.15rem;
      text-decoration: none;
      color: inherit;
      min-width: 0;
    }
    .row-main:hover strong {
      color: var(--orange-600);
    }
    .desc {
      display: -webkit-box;
      -webkit-line-clamp: 2;
      line-clamp: 2;
      -webkit-box-orient: vertical;
      overflow: hidden;
    }
  `,
})
export class TicketList {
  readonly auth = inject(AuthService);
  private readonly tickets = inject(TicketService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);

  private readonly all = signal<Ticket[]>([]);
  readonly loading = signal(true);
  readonly error = signal('');
  readonly tab = signal<Tab>('ACTIVE');

  readonly visible = computed(() => {
    const list = this.all();
    switch (this.tab()) {
      case 'ACTIVE':
        return list.filter((t) => t.status === 'OPEN' || t.status === 'IN_PROGRESS');
      case 'DONE':
        return list.filter((t) => t.status === 'CLOSED' || t.status === 'CANCELLED');
      default:
        return list;
    }
  });

  constructor() {
    // A status in the URL (from the dashboard tiles) picks the opening tab.
    const status = this.route.snapshot.queryParamMap.get('status') as TicketStatus | null;
    if (status) {
      this.tab.set(status === 'CLOSED' || status === 'CANCELLED' ? 'DONE' : 'ACTIVE');
    }
    this.load();
  }

  private load(): void {
    this.tickets.list().subscribe({
      next: (list) => {
        this.all.set(list);
        this.loading.set(false);
      },
      error: (err) => {
        this.error.set(errorMessage(err, 'Não foi possível carregar os tickets.'));
        this.loading.set(false);
      },
    });
  }

  setTab(tab: Tab): void {
    this.tab.set(tab);
    // Keep the URL honest so the view survives a reload.
    void this.router.navigate([], { relativeTo: this.route, queryParams: {} });
  }

  label(status: TicketStatus): string {
    return TICKET_STATUS_LABEL[status];
  }
}
