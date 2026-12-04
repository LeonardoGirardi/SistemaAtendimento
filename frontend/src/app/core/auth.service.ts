import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import { LoginResponse, User } from './models';
import { environment } from '../../environments/environment';

const TOKEN_KEY = 'helpdesk.token';
const USER_KEY = 'helpdesk.user';

/**
 * Holds the session.
 *
 * <p>Replaces the desktop SessionService, a static singleton that kept the
 * logged-in user for the lifetime of the JVM.
 *
 * <p>The token is kept in localStorage so a page reload does not sign the user
 * out. That trades a little XSS exposure for usable navigation, which is the
 * usual compromise for a stateless-JWT SPA; the alternative is a refresh-token
 * cookie flow, which the API does not implement.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);

  private readonly currentUser = signal<User | null>(this.restoreUser());

  readonly user = this.currentUser.asReadonly();
  readonly isLoggedIn = computed(() => this.currentUser() !== null);
  readonly isAdmin = computed(() => this.currentUser()?.accountType === 'ADMIN');

  login(username: string, password: string): Observable<LoginResponse> {
    return this.http
      .post<LoginResponse>(`${environment.apiUrl}/auth/login`, { username, password })
      .pipe(
        tap((response) => {
          localStorage.setItem(TOKEN_KEY, response.accessToken);
          localStorage.setItem(USER_KEY, JSON.stringify(response.user));
          this.currentUser.set(response.user);
        }),
      );
  }

  register(username: string, email: string, password: string): Observable<User> {
    return this.http.post<User>(`${environment.apiUrl}/auth/register`, {
      username,
      email,
      password,
    });
  }

  logout(): void {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
    this.currentUser.set(null);
    void this.router.navigate(['/login']);
  }

  token(): string | null {
    return localStorage.getItem(TOKEN_KEY);
  }

  private restoreUser(): User | null {
    const raw = localStorage.getItem(USER_KEY);
    if (!raw || !localStorage.getItem(TOKEN_KEY)) {
      return null;
    }
    try {
      return JSON.parse(raw) as User;
    } catch {
      // Corrupted entry: drop it rather than wedging the app on every load.
      localStorage.removeItem(USER_KEY);
      return null;
    }
  }
}
