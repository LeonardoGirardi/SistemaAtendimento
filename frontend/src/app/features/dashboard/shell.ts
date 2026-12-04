import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../../core/auth.service';

/**
 * Signed-in layout: a sidebar plus the routed page.
 *
 * <p>Replaces ViewFactory, which swapped FXML scenes on a single JavaFX Stage.
 * Here the router owns navigation, so every screen has a URL that can be
 * linked, bookmarked and reloaded.
 */
@Component({
  selector: 'app-shell',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <div class="layout">
      <aside class="sidebar">
        <div class="brand">
          <span class="brand-mark">SA</span>
          <span class="brand-text">Central de<br />Atendimento</span>
        </div>

        <nav>
          <a
            routerLink="/dashboard"
            routerLinkActive="active"
            [routerLinkActiveOptions]="{ exact: true }"
          >
            Painel
          </a>
          <a routerLink="/tickets" routerLinkActive="active">Tickets</a>
          @if (!auth.isAdmin()) {
            <a routerLink="/tickets/new" routerLinkActive="active">Novo ticket</a>
          }
          <a routerLink="/faq" routerLinkActive="active">FAQ</a>
          @if (auth.isAdmin()) {
            <a routerLink="/clients" routerLinkActive="active">Clientes</a>
          }
        </nav>

        <div class="account">
          <div class="who">
            <strong>{{ auth.user()?.username }}</strong>
            <span class="role">{{ auth.isAdmin() ? 'Atendente' : 'Cliente' }}</span>
          </div>
          <button class="btn btn-sm btn-ghost logout" type="button" (click)="auth.logout()">
            Sair
          </button>
        </div>
      </aside>

      <main class="content">
        <router-outlet />
      </main>
    </div>
  `,
  styles: `
    .layout {
      display: grid;
      grid-template-columns: 15rem 1fr;
      min-height: 100vh;
    }
    .sidebar {
      display: flex;
      flex-direction: column;
      background: var(--navy-900);
      color: #fff;
      padding: 1.25rem 1rem;
    }
    .brand {
      display: flex;
      align-items: center;
      gap: 0.65rem;
      margin-bottom: 1.75rem;
    }
    .brand-mark {
      display: grid;
      place-items: center;
      width: 2.25rem;
      height: 2.25rem;
      border-radius: var(--radius-sm);
      background: var(--orange-500);
      font-weight: 800;
      flex: none;
    }
    .brand-text {
      font-size: 0.9rem;
      font-weight: 600;
      line-height: 1.2;
    }
    nav {
      display: flex;
      flex-direction: column;
      gap: 0.15rem;
      flex: 1;
    }
    nav a {
      padding: 0.6rem 0.75rem;
      border-radius: var(--radius-sm);
      color: rgb(255 255 255 / 78%);
      text-decoration: none;
      font-size: 0.92rem;
      font-weight: 500;
    }
    nav a:hover {
      background: rgb(255 255 255 / 8%);
      color: #fff;
    }
    nav a.active {
      background: var(--orange-500);
      color: #fff;
      font-weight: 600;
    }
    .account {
      border-top: 1px solid rgb(255 255 255 / 15%);
      padding-top: 0.9rem;
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 0.5rem;
    }
    .who {
      display: flex;
      flex-direction: column;
      font-size: 0.85rem;
      min-width: 0;
    }
    .who strong {
      overflow: hidden;
      text-overflow: ellipsis;
    }
    .role {
      color: rgb(255 255 255 / 60%);
      font-size: 0.75rem;
    }
    .logout {
      color: #fff;
      flex: none;
    }
    .logout:hover {
      background: rgb(255 255 255 / 12%);
    }
    .content {
      padding: 2rem;
      max-width: 70rem;
      width: 100%;
    }

    @media (max-width: 48rem) {
      .layout {
        grid-template-columns: 1fr;
      }
      .sidebar {
        flex-direction: row;
        align-items: center;
        gap: 1rem;
        overflow-x: auto;
      }
      nav {
        flex-direction: row;
      }
      .brand-text {
        display: none;
      }
      .content {
        padding: 1.25rem;
      }
    }
  `,
})
export class Shell {
  readonly auth = inject(AuthService);
}
