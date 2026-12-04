import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { TicketService } from '../../core/ticket.service';
import { errorMessage } from '../../core/error-message';

@Component({
  selector: 'app-new-ticket',
  imports: [FormsModule],
  template: `
    <h1>Abrir um ticket</h1>
    <p class="muted">Descreva o problema. Você pode anexar arquivos depois de criar o ticket.</p>

    @if (error()) {
      <div class="alert alert-error">{{ error() }}</div>
    }

    <form class="card form" (ngSubmit)="submit()">
      <div class="field">
        <label for="subject">Assunto</label>
        <input
          id="subject"
          name="subject"
          [(ngModel)]="subject"
          minlength="5"
          maxlength="150"
          required
        />
        <span class="muted">Entre 5 e 150 caracteres.</span>
      </div>

      <div class="field">
        <label for="description">Descrição</label>
        <textarea
          id="description"
          name="description"
          [(ngModel)]="description"
          minlength="10"
          maxlength="5000"
          required
        ></textarea>
        <span class="muted">{{ description.length }} / 5000</span>
      </div>

      <div class="actions">
        <button class="btn btn-secondary" type="button" (click)="cancel()">Cancelar</button>
        <button class="btn btn-primary" type="submit" [disabled]="loading()">
          @if (loading()) {
            <span class="spinner"></span>
          } @else {
            Criar ticket
          }
        </button>
      </div>
    </form>
  `,
  styles: `
    .form {
      max-width: 40rem;
      margin-top: 1.25rem;
    }
    .actions {
      display: flex;
      justify-content: flex-end;
      gap: 0.6rem;
    }
  `,
})
export class NewTicket {
  private readonly tickets = inject(TicketService);
  private readonly router = inject(Router);

  subject = '';
  description = '';
  readonly loading = signal(false);
  readonly error = signal('');

  submit(): void {
    if (this.loading()) {
      return;
    }
    this.loading.set(true);
    this.error.set('');

    this.tickets.create(this.subject, this.description).subscribe({
      next: (ticket) => void this.router.navigate(['/tickets', ticket.id]),
      error: (err) => {
        this.error.set(errorMessage(err, 'Não foi possível criar o ticket.'));
        this.loading.set(false);
      },
    });
  }

  cancel(): void {
    void this.router.navigate(['/tickets']);
  }
}
