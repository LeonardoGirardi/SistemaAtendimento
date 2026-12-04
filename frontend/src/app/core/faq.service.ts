import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Faq } from './models';

@Injectable({ providedIn: 'root' })
export class FaqService {
  private readonly http = inject(HttpClient);
  private readonly base = `${environment.apiUrl}/faqs`;

  list(): Observable<Faq[]> {
    return this.http.get<Faq[]>(this.base);
  }

  create(question: string, answer: string): Observable<Faq> {
    return this.http.post<Faq>(this.base, { question, answer });
  }
}
