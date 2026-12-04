/** Types mirroring the backend DTOs in com.girardi.helpdesk.web.dto. */

export type AccountType = 'ADMIN' | 'CLIENT';
export type TicketStatus = 'OPEN' | 'IN_PROGRESS' | 'CLOSED' | 'CANCELLED';
export type InteractionStatus = 'SENT' | 'READ';

export interface User {
  id: string;
  username: string;
  email: string;
  accountType: AccountType;
  active: boolean;
  createdAt: string;
}

export interface LoginResponse {
  accessToken: string;
  tokenType: string;
  expiresAt: string;
  user: User;
}

export interface Ticket {
  id: string;
  subject: string;
  description: string;
  status: TicketStatus;
  createdByUsername: string;
  createdById: string;
  supportUsername: string | null;
  createdAt: string;
  updatedAt: string | null;
}

export interface Interaction {
  id: string;
  message: string;
  status: InteractionStatus;
  sentByUsername: string;
  fromSupport: boolean;
  createdAt: string;
}

export interface Attachment {
  id: string;
  filename: string;
  contentType: string;
  sizeBytes: number;
  uploadedByUsername: string;
  createdAt: string;
}

export interface Faq {
  id: string;
  question: string;
  answer: string;
  createdByUsername: string;
  createdAt: string;
}

/** Error body produced by GlobalExceptionHandler. */
export interface ApiError {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  path: string;
  fieldErrors?: Record<string, string>;
}

/**
 * Portuguese labels for the statuses.
 *
 * <p>In the desktop app these lived in TicketStatus.toString(). Keeping them
 * here leaves the API language-neutral.
 */
export const TICKET_STATUS_LABEL: Record<TicketStatus, string> = {
  OPEN: 'Aberto',
  IN_PROGRESS: 'Em andamento',
  CLOSED: 'Resolvido',
  CANCELLED: 'Cancelado',
};

export const TERMINAL_STATUSES: TicketStatus[] = ['CLOSED', 'CANCELLED'];

export function isTerminal(status: TicketStatus): boolean {
  return TERMINAL_STATUSES.includes(status);
}
