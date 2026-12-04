import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { errorMessage } from '../../core/error-message';

@Component({
  selector: 'app-register',
  imports: [FormsModule, RouterLink],
  template: `
    <div class="auth-shell">
      <form class="card auth-card" (ngSubmit)="submit()">
        <h1>Criar conta</h1>
        <p class="muted">Contas criadas aqui são sempre de cliente.</p>

        @if (error()) {
          <div class="alert alert-error">{{ error() }}</div>
        }

        <div class="field">
          <label for="username">Usuário</label>
          <input id="username" name="username" [(ngModel)]="username" minlength="3" required />
          <span class="muted">Letras, números, ponto, hífen e sublinhado.</span>
        </div>

        <div class="field">
          <label for="email">E-mail</label>
          <input id="email" name="email" type="email" [(ngModel)]="email" required />
        </div>

        <div class="field">
          <label for="password">Senha</label>
          <input
            id="password"
            name="password"
            type="password"
            [(ngModel)]="password"
            minlength="8"
            autocomplete="new-password"
            required
          />
          <span class="muted">Mínimo de 8 caracteres.</span>
        </div>

        <button class="btn btn-primary" type="submit" [disabled]="loading()">
          @if (loading()) {
            <span class="spinner"></span>
          } @else {
            Cadastrar
          }
        </button>

        <p class="muted signup">Já tem conta? <a routerLink="/login">Entrar</a></p>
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
export class Register {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  username = '';
  email = '';
  password = '';
  readonly loading = signal(false);
  readonly error = signal('');

  submit(): void {
    if (this.loading()) {
      return;
    }
    this.loading.set(true);
    this.error.set('');

    this.auth.register(this.username, this.email, this.password).subscribe({
      next: () => {
        // Sign straight in so the user is not asked for the same details twice.
        this.auth.login(this.username, this.password).subscribe({
          next: () => void this.router.navigate(['/dashboard']),
          error: () => void this.router.navigate(['/login']),
        });
      },
      error: (err) => {
        this.error.set(errorMessage(err, 'Não foi possível criar a conta.'));
        this.loading.set(false);
      },
    });
  }
}
