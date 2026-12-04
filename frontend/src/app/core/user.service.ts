import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { User } from './models';

@Injectable({ providedIn: 'root' })
export class UserService {
  private readonly http = inject(HttpClient);

  /** Agents only; enforced by the API, not just by hiding the menu entry. */
  clients(): Observable<User[]> {
    return this.http.get<User[]>(`${environment.apiUrl}/users/clients`);
  }
}
