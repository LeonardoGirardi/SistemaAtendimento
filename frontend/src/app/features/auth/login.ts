import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { errorMessage } from '../../core/error-message';

@Component({
  selector: 'app-login',
  imports: [FormsModule, RouterLink],
  template: `
    <div class="auth-shell">
      <form class="card auth-card" (ngSubmit)="submit()">
        <h1>Central de Atendimento</h1>
        <p class="muted">Entre para abrir e acompanhar seus tickets.</p>

        @if (error()) {
          <div class="alert alert-error">{{ error() }}</div>
        }

        <div class="field">
          <label for="username">Usuário</label>
          <input
            id="username"
            name="username"
            [(ngModel)]="username"
            autocomplete="username"
            required
          />
        </div>

        <div class="field">
          <label for="password">Senha</label>
          <input
            id="password"
            name="password"
            type="password"
            [(ngModel)]="password"
            autocomplete="current-password"
            required
          />
        </div>

        <button
          class="btn btn-primary"
          type="submit"
          [disabled]="loading() || !username || !password"
        >
          @if (loading()) {
            <span class="spinner"></span>
          } @else {
            Entrar
          }
        </button>

        <p class="muted signup">Não tem conta? <a routerLink="/register">Cadastre-se</a></p>
      </form>
    </div>
  `,
  styles: `
    .auth-shell {
      min-height: 100vh;
      display: grid;
      place-items: center;
      padding: 1.5rem;
      background: linear-gradient(135deg, var(--navy-900), var(--navy-700));
    }
    .auth-card {
      width: 100%;
      max-width: 23rem;
    }
    .auth-card h1 {
      font-size: 1.4rem;
    }
    .auth-card .btn {
      width: 100%;
    }
    .signup {
      text-align: center;
      margin: 1rem 0 0;
    }
  `,
})
export class Login {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  username = '';
  password = '';
  readonly loading = signal(false);
  readonly error = signal('');

  submit(): void {
    if (this.loading()) {
      return;
    }
    this.loading.set(true);
    this.error.set('');

    this.auth.login(this.username, this.password).subscribe({
      next: () => void this.router.navigate(['/dashboard']),
      error: (err) => {
        // The API answers 401 with one message for any bad credential, so the
        // response cannot be used to discover which usernames exist.
        this.error.set(errorMessage(err, 'Usuário ou senha inválidos.'));
        this.loading.set(false);
      },
    });
  }
}
