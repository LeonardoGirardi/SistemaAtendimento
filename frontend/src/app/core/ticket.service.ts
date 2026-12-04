import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Attachment, Interaction, Ticket, TicketStatus } from './models';

@Injectable({ providedIn: 'root' })
export class TicketService {
  private readonly http = inject(HttpClient);
  private readonly base = `${environment.apiUrl}/tickets`;

  /** The backend scopes this by role: agents get everything, clients their own. */
  list(statuses?: TicketStatus[]): Observable<Ticket[]> {
    const query = statuses?.length ? `?status=${statuses.join(',')}` : '';
    return this.http.get<Ticket[]>(`${this.base}${query}`);
  }

  get(id: string): Observable<Ticket> {
    return this.http.get<Ticket>(`${this.base}/${id}`);
  }

  create(subject: string, description: string): Observable<Ticket> {
    return this.http.post<Ticket>(this.base, { subject, description });
  }

  updateStatus(id: string, status: TicketStatus): Observable<Ticket> {
    return this.http.patch<Ticket>(`${this.base}/${id}/status`, { status });
  }

  interactions(id: string): Observable<Interaction[]> {
    return this.http.get<Interaction[]>(`${this.base}/${id}/interactions`);
  }

  addInteraction(id: string, message: string): Observable<Interaction> {
    return this.http.post<Interaction>(`${this.base}/${id}/interactions`, { message });
  }

  attachments(id: string): Observable<Attachment[]> {
    return this.http.get<Attachment[]>(`${this.base}/${id}/attachments`);
  }

  upload(id: string, file: File): Observable<Attachment> {
    const form = new FormData();
    form.append('file', file);
    return this.http.post<Attachment>(`${this.base}/${id}/attachments`, form);
  }

  /**
   * Downloads as a blob rather than navigating, because the endpoint needs the
   * Authorization header that a plain link would not send.
   */
  download(attachmentId: string): Observable<Blob> {
    return this.http.get(`${environment.apiUrl}/attachments/${attachmentId}/download`, {
      responseType: 'blob',
    });
  }
}
