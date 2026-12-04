package com.girardi.helpdesk.domain.enums;

/**
 * Lifecycle of a ticket.
 *
 * <p>Display labels deliberately live in the frontend i18n layer rather than in
 * {@code toString()} as they did in the desktop version, so the API stays
 * language-neutral.
 */
public enum TicketStatus {
    OPEN,
    IN_PROGRESS,
    CLOSED,
    CANCELLED;

    /** A ticket in a terminal state accepts no further interactions. */
    public boolean isTerminal() {
        return this == CLOSED || this == CANCELLED;
    }
}
