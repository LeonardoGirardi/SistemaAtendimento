import { HttpErrorResponse } from '@angular/common/http';
import { describe, expect, it } from 'vitest';
import { errorMessage } from './error-message';

describe('errorMessage', () => {
  it('prefers the API message from GlobalExceptionHandler', () => {
    const error = new HttpErrorResponse({
      status: 400,
      error: { message: 'Cannot add interaction to a CLOSED ticket' },
    });

    expect(errorMessage(error)).toBe('Cannot add interaction to a CLOSED ticket');
  });

  it('flattens per-field validation errors into one line', () => {
    const error = new HttpErrorResponse({
      status: 400,
      error: {
        message: 'Validation failed',
        fieldErrors: { email: 'must be a well-formed email address', password: 'too short' },
      },
    });

    expect(errorMessage(error)).toBe(
      'email: must be a well-formed email address · password: too short',
    );
  });

  it('reports an unreachable server distinctly from a rejected request', () => {
    const offline = new HttpErrorResponse({ status: 0 });

    expect(errorMessage(offline)).toBe('Não foi possível contatar o servidor.');
  });

  it('falls back when the body carries no usable message', () => {
    const error = new HttpErrorResponse({ status: 500, error: {} });

    expect(errorMessage(error, 'fallback text')).toBe('fallback text');
  });

  it('falls back for anything that is not an HTTP error', () => {
    expect(errorMessage(new Error('boom'), 'fallback text')).toBe('fallback text');
  });
});
