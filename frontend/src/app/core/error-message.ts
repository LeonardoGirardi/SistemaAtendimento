import { HttpErrorResponse } from '@angular/common/http';
import { ApiError } from './models';

/** Turns an API error body into one line fit for a user. */
export function errorMessage(
  error: unknown,
  fallback = 'Algo deu errado. Tente novamente.',
): string {
  if (!(error instanceof HttpErrorResponse)) {
    return fallback;
  }
  if (error.status === 0) {
    return 'Não foi possível contatar o servidor.';
  }

  const body = error.error as ApiError | undefined;
  if (body?.fieldErrors && Object.keys(body.fieldErrors).length > 0) {
    return Object.entries(body.fieldErrors)
      .map(([field, message]) => `${field}: ${message}`)
      .join(' · ');
  }
  return body?.message?.trim() || fallback;
}
