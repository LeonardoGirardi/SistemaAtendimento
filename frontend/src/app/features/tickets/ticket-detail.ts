import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { TicketService } from '../../core/ticket.service';
import {
  Attachment,
  Interaction,
  Ticket,
  TICKET_STATUS_LABEL,
  TicketStatus,
  isTerminal,
} from '../../core/models';
import { errorMessage } from '../../core/error-message';

/** The conversation thread, attachments and (for agents) the status control. */
@Component({
  selector: 'app-ticket-detail',
  imports: [FormsModule, DatePipe, RouterLink],
  template: `
    @if (loading()) {
      <p class="muted">Carregando…</p>
    } @else if (!ticket()) {
      <div class="card empty">
        <p>{{ error() || 'Ticket não encontrado.' }}</p>
        <a class="btn btn-secondary" routerLink="/tickets">Voltar</a>
      </div>
    } @else {
      <a class="back" routerLink="/tickets">&larr; Todos os tickets</a>

      <header class="head card">
        <div class="head-main">
          <h1>{{ ticket()!.subject }}</h1>
          <p class="muted">
            Aberto por {{ ticket()!.createdByUsername }} em
            {{ ticket()!.createdAt | date: 'dd/MM/yyyy HH:mm' }}
            @if (ticket()!.supportUsername) {
              · atendente: {{ ticket()!.supportUsername }}
            }
          </p>
          <p class="description">{{ ticket()!.description }}</p>
        </div>

        <div class="head-side">
          <span class="badge" [class]="'badge-' + ticket()!.status">{{
            label(ticket()!.status)
          }}</span>

          @if (auth.isAdmin()) {
            <div class="field status-field">
              <label for="status">Alterar status</label>
              <select
                id="status"
                [ngModel]="ticket()!.status"
                (ngModelChange)="changeStatus($event)"
                name="status"
              >
                @for (s of statuses; track s) {
                  <option [value]="s">{{ label(s) }}</option>
                }
              </select>
            </div>
          }
        </div>
      </header>

      @if (error()) {
        <div class="alert alert-error">{{ error() }}</div>
      }

      @if (readOnly()) {
        <div class="alert alert-info">
          Este ticket está {{ label(ticket()!.status).toLowerCase() }} e não aceita novas mensagens.
        </div>
      }

      <section class="thread">
        <h2>Conversa</h2>

        @if (interactions().length === 0) {
          <p class="muted">Nenhuma mensagem ainda.</p>
        } @else {
          <ul class="messages">
            @for (m of interactions(); track m.id) {
              <li class="message" [class.from-support]="m.fromSupport">
                <div class="bubble">
                  <div class="meta">
                    <strong>{{ m.sentByUsername }}</strong>
                    <span class="muted">{{ m.createdAt | date: 'dd/MM HH:mm' }}</span>
                  </div>
                  <p>{{ m.message }}</p>
                </div>
              </li>
            }
          </ul>
        }

        @if (!readOnly()) {
          <form class="reply" (ngSubmit)="send()">
            <textarea
              name="message"
              [(ngModel)]="draft"
              placeholder="Escreva uma mensagem…"
              maxlength="5000"
              required
            ></textarea>
            <button class="btn btn-primary" type="submit" [disabled]="sending() || !draft.trim()">
              @if (sending()) {
                <span class="spinner"></span>
              } @else {
                Enviar
              }
            </button>
          </form>
        }
      </section>

      <section class="files">
        <h2>Anexos</h2>

        @if (attachments().length === 0) {
          <p class="muted">Nenhum anexo.</p>
        } @else {
          <ul class="list">
            @for (a of attachments(); track a.id) {
              <li class="card file">
                <div class="file-main">
                  <strong>{{ a.filename }}</strong>
                  <span class="muted">
                    {{ formatSize(a.sizeBytes) }} · {{ a.uploadedByUsername }} ·
                    {{ a.createdAt | date: 'dd/MM/yyyy HH:mm' }}
                  </span>
                </div>
                <button class="btn btn-sm btn-secondary" type="button" (click)="download(a)">
                  Baixar
                </button>
              </li>
            }
          </ul>
        }

        @if (!readOnly()) {
          <div class="upload">
            <input type="file" (change)="pick($event)" [disabled]="uploading()" />
            @if (uploading()) {
              <span class="muted">Enviando…</span>
            }
          </div>
          <p class="muted">Até 10 MB por arquivo.</p>
        }
      </section>
    }
  `,
  styles: `
    .back {
      display: inline-block;
      margin-bottom: 0.9rem;
      font-size: 0.9rem;
      text-decoration: none;
    }
    .head {
      display: flex;
      justify-content: space-between;
      gap: 1.5rem;
      flex-wrap: wrap;
      margin-bottom: 1.5rem;
    }
    .head-main {
      min-width: 0;
      flex: 1;
    }
    .head-main h1 {
      font-size: 1.3rem;
    }
    .head-main p {
      margin: 0.25rem 0 0;
    }
    .description {
      margin-top: 0.75rem !important;
      white-space: pre-wrap;
    }
    .head-side {
      display: flex;
      flex-direction: column;
      align-items: flex-end;
      gap: 0.75rem;
    }
    .status-field {
      margin: 0;
      align-items: flex-end;
    }
    h2 {
      font-size: 1.05rem;
      margin-top: 2rem;
    }
    .messages {
      list-style: none;
      margin: 0 0 1rem;
      padding: 0;
      display: flex;
      flex-direction: column;
      gap: 0.6rem;
    }
    .message {
      display: flex;
    }
    .message.from-support {
      justify-content: flex-end;
    }
    .bubble {
      max-width: 34rem;
      padding: 0.7rem 0.9rem;
      border-radius: var(--radius);
      background: #fff;
      border: 1px solid var(--grey-200);
      box-shadow: var(--shadow-sm);
    }
    .from-support .bubble {
      background: var(--navy-100);
      border-color: #cfd6ea;
    }
    .bubble p {
      margin: 0.35rem 0 0;
      white-space: pre-wrap;
    }
    .meta {
      display: flex;
      align-items: baseline;
      gap: 0.5rem;
      font-size: 0.85rem;
    }
    .reply {
      display: flex;
      flex-direction: column;
      gap: 0.6rem;
      align-items: flex-end;
    }
    .reply textarea {
      width: 100%;
      min-height: 5.5rem;
    }
    .list {
      list-style: none;
      margin: 0;
      padding: 0;
      display: flex;
      flex-direction: column;
      gap: 0.5rem;
    }
    .file {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 1rem;
      padding: 0.75rem 1rem;
    }
    .file-main {
      display: flex;
      flex-direction: column;
      min-width: 0;
    }
    .upload {
      display: flex;
      align-items: center;
      gap: 0.75rem;
      margin-top: 0.9rem;
    }
  `,
})
export class TicketDetail {
  readonly auth = inject(AuthService);
  private readonly tickets = inject(TicketService);
  private readonly route = inject(ActivatedRoute);

  readonly statuses: TicketStatus[] = ['OPEN', 'IN_PROGRESS', 'CLOSED', 'CANCELLED'];

  private readonly id = this.route.snapshot.paramMap.get('id')!;

  readonly ticket = signal<Ticket | null>(null);
  readonly interactions = signal<Interaction[]>([]);
  readonly attachments = signal<Attachment[]>([]);

  readonly loading = signal(true);
  readonly sending = signal(false);
  readonly uploading = signal(false);
  readonly error = signal('');

  draft = '';

  /** Mirrors the backend rule: a CLOSED or CANCELLED ticket is read-only. */
  readonly readOnly = computed(() => {
    const t = this.ticket();
    return t ? isTerminal(t.status) : true;
  });

  constructor() {
    this.loadAll();
  }

  private loadAll(): void {
    this.tickets.get(this.id).subscribe({
      next: (t) => {
        this.ticket.set(t);
        this.loading.set(false);
        this.refreshThread();
        this.refreshFiles();
      },
      error: (err) => {
        this.error.set(errorMessage(err, 'Não foi possível abrir o ticket.'));
        this.loading.set(false);
      },
    });
  }

  private refreshThread(): void {
    this.tickets.interactions(this.id).subscribe({
      next: (list) => this.interactions.set(list),
      error: () => this.error.set('Não foi possível carregar a conversa.'),
    });
  }

  private refreshFiles(): void {
    this.tickets.attachments(this.id).subscribe({
      next: (list) => this.attachments.set(list),
      error: () => this.error.set('Não foi possível carregar os anexos.'),
    });
  }

  send(): void {
    const message = this.draft.trim();
    if (!message || this.sending()) {
      return;
    }
    this.sending.set(true);
    this.error.set('');

    this.tickets.addInteraction(this.id, message).subscribe({
      next: () => {
        this.draft = '';
        this.sending.set(false);
        this.refreshThread();
        // An agent's reply can move the ticket to IN_PROGRESS server-side, so
        // re-read it rather than guessing the new status here.
        this.tickets.get(this.id).subscribe({ next: (t) => this.ticket.set(t) });
      },
      error: (err) => {
        this.error.set(errorMessage(err, 'Não foi possível enviar a mensagem.'));
        this.sending.set(false);
      },
    });
  }

  changeStatus(status: TicketStatus): void {
    const current = this.ticket();
    if (!current || current.status === status) {
      return;
    }
    this.error.set('');
    this.tickets.updateStatus(this.id, status).subscribe({
      next: (t) => this.ticket.set(t),
      error: (err) => this.error.set(errorMessage(err, 'Não foi possível alterar o status.')),
    });
  }

  pick(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (!file) {
      return;
    }
    this.uploading.set(true);
    this.error.set('');

    this.tickets.upload(this.id, file).subscribe({
      next: () => {
        this.uploading.set(false);
        input.value = '';
        this.refreshFiles();
      },
      error: (err) => {
        this.error.set(errorMessage(err, 'Não foi possível enviar o arquivo.'));
        this.uploading.set(false);
        input.value = '';
      },
    });
  }

  /**
   * Fetches the bytes with the auth header, then hands them to the browser as
   * an object URL. A plain href would omit the Authorization header and 401.
   */
  download(attachment: Attachment): void {
    this.tickets.download(attachment.id).subscribe({
      next: (blob) => {
        const url = URL.createObjectURL(blob);
        const link = document.createElement('a');
        link.href = url;
        link.download = attachment.filename;
        link.click();
        URL.revokeObjectURL(url);
      },
      error: (err) => this.error.set(errorMessage(err, 'Não foi possível baixar o arquivo.')),
    });
  }

  label(status: TicketStatus): string {
    return TICKET_STATUS_LABEL[status];
  }

  formatSize(bytes: number): string {
    if (bytes < 1024) {
      return `${bytes} B`;
    }
    if (bytes < 1024 * 1024) {
      return `${(bytes / 1024).toFixed(1)} KB`;
    }
    return `${(bytes / 1024 / 1024).toFixed(1)} MB`;
  }
}
