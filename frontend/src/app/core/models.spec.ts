import { describe, expect, it } from 'vitest';
import { TICKET_STATUS_LABEL, TicketStatus, isTerminal } from './models';

describe('ticket status', () => {
  it('treats only CLOSED and CANCELLED as terminal, matching TicketStatus.isTerminal() on the server', () => {
    expect(isTerminal('CLOSED')).toBe(true);
    expect(isTerminal('CANCELLED')).toBe(true);
    expect(isTerminal('OPEN')).toBe(false);
    expect(isTerminal('IN_PROGRESS')).toBe(false);
  });

  it('labels every status the API can return', () => {
    const all: TicketStatus[] = ['OPEN', 'IN_PROGRESS', 'CLOSED', 'CANCELLED'];

    for (const status of all) {
      expect(TICKET_STATUS_LABEL[status]).toBeTruthy();
    }
  });
});
