import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideHttpClient } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { beforeEach, describe, expect, it } from 'vitest';
import { AuthService } from './auth.service';
import { LoginResponse } from './models';

const adminLogin: LoginResponse = {
  accessToken: 'a-token',
  tokenType: 'Bearer',
  expiresAt: '2099-01-01T00:00:00Z',
  user: {
    id: '11111111-1111-1111-1111-111111111111',
    username: 'admin',
    email: 'admin@helpdesk.local',
    accountType: 'ADMIN',
    active: true,
    createdAt: '2026-01-01T00:00:00Z',
  },
};

describe('AuthService', () => {
  let auth: AuthService;
  let http: HttpTestingController;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        // logout() navigates to /login, so the test router must know the route.
        provideRouter([{ path: 'login', children: [] }]),
      ],
    });
    auth = TestBed.inject(AuthService);
    http = TestBed.inject(HttpTestingController);
  });

  it('starts signed out', () => {
    expect(auth.isLoggedIn()).toBe(false);
    expect(auth.isAdmin()).toBe(false);
    expect(auth.token()).toBeNull();
  });

  it('stores the token and exposes the role after a successful login', () => {
    auth.login('admin', 'secret').subscribe();
    http.expectOne({ method: 'POST', url: '/api/auth/login' }).flush(adminLogin);

    expect(auth.isLoggedIn()).toBe(true);
    expect(auth.isAdmin()).toBe(true);
    expect(auth.token()).toBe('a-token');
    expect(auth.user()?.username).toBe('admin');
  });

  it('does not treat a client as an admin', () => {
    auth.login('alice', 'secret').subscribe();
    http.expectOne({ method: 'POST', url: '/api/auth/login' }).flush({
      ...adminLogin,
      user: { ...adminLogin.user, username: 'alice', accountType: 'CLIENT' },
    });

    expect(auth.isLoggedIn()).toBe(true);
    expect(auth.isAdmin()).toBe(false);
  });

  it('clears the session on logout', () => {
    auth.login('admin', 'secret').subscribe();
    http.expectOne({ method: 'POST', url: '/api/auth/login' }).flush(adminLogin);

    auth.logout();

    expect(auth.isLoggedIn()).toBe(false);
    expect(auth.token()).toBeNull();
    expect(localStorage.getItem('helpdesk.token')).toBeNull();
  });

  it('survives a reload by restoring the stored session', () => {
    localStorage.setItem('helpdesk.token', 'a-token');
    localStorage.setItem('helpdesk.user', JSON.stringify(adminLogin.user));

    // A fresh instance stands in for a page reload: it reads localStorage in
    // its field initialiser, exactly as it would on bootstrap.
    const restored = TestBed.runInInjectionContext(() => new AuthService());

    expect(restored.isLoggedIn()).toBe(true);
    expect(restored.isAdmin()).toBe(true);
    expect(restored.user()?.username).toBe('admin');
  });

  it('ignores a corrupted stored user instead of failing to start', () => {
    localStorage.setItem('helpdesk.token', 'a-token');
    localStorage.setItem('helpdesk.user', '{not json');

    const restored = TestBed.runInInjectionContext(() => new AuthService());

    expect(restored.isLoggedIn()).toBe(false);
    expect(localStorage.getItem('helpdesk.user')).toBeNull();
  });
});
