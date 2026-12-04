import { Component, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { UserService } from '../../core/user.service';
import { User } from '../../core/models';
import { errorMessage } from '../../core/error-message';

/** Agent-only client directory. Guarded in the router and again by the API. */
@Component({
  selector: 'app-clients',
  imports: [DatePipe],
  template: `
    <h1>Clientes</h1>
    <p class="muted">Contas de cliente cadastradas no sistema.</p>

    @if (error()) {
      <div class="alert alert-error">{{ error() }}</div>
    }

    @if (loading()) {
      <p class="muted">Carregando…</p>
    } @else if (clients().length === 0) {
      <div class="card empty">Nenhum cliente cadastrado.</div>
    } @else {
      <div class="card table-wrap">
        <table>
          <thead>
            <tr>
              <th>Usuário</th>
              <th>E-mail</th>
              <th>Situação</th>
              <th>Cadastro</th>
            </tr>
          </thead>
          <tbody>
            @for (c of clients(); track c.id) {
              <tr>
                <td>
                  <strong>{{ c.username }}</strong>
                </td>
                <td>{{ c.email }}</td>
                <td>
                  <span class="badge" [class]="c.active ? 'badge-CLOSED' : 'badge-CANCELLED'">
                    {{ c.active ? 'Ativo' : 'Inativo' }}
                  </span>
                </td>
                <td class="muted">{{ c.createdAt | date: 'dd/MM/yyyy' }}</td>
              </tr>
            }
          </tbody>
        </table>
      </div>
    }
  `,
  styles: `
    .table-wrap {
      margin-top: 1.25rem;
      padding: 0;
      overflow-x: auto;
    }
    table {
      width: 100%;
      border-collapse: collapse;
      font-size: 0.92rem;
    }
    th,
    td {
      text-align: left;
      padding: 0.75rem 1rem;
      border-bottom: 1px solid var(--grey-100);
      white-space: nowrap;
    }
    th {
      font-size: 0.8rem;
      text-transform: uppercase;
      letter-spacing: 0.04em;
      color: var(--grey-600);
      background: var(--grey-050);
    }
    tbody tr:last-child td {
      border-bottom: none;
    }
    tbody tr:hover {
      background: var(--grey-050);
    }
  `,
})
export class Clients {
  private readonly users = inject(UserService);

  readonly clients = signal<User[]>([]);
  readonly loading = signal(true);
  readonly error = signal('');

  constructor() {
    this.users.clients().subscribe({
      next: (list) => {
        this.clients.set(list);
        this.loading.set(false);
      },
      error: (err) => {
        this.error.set(errorMessage(err, 'Não foi possível carregar os clientes.'));
        this.loading.set(false);
      },
    });
  }
}
