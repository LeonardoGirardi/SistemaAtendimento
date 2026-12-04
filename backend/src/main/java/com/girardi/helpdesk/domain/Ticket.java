package com.girardi.helpdesk.domain;

import com.girardi.helpdesk.domain.enums.TicketStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** A support request raised by a client and worked by an agent. */
@Getter
@Setter
@Entity
@Table(name = "tickets")
public class Ticket extends AuditableEntity {

    @Column(name = "subject", nullable = false, length = 150)
    private String subject;

    @Column(name = "description", nullable = false, columnDefinition = "text")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private TicketStatus status = TicketStatus.OPEN;

    /** Agent handling the ticket; null until an admin picks it up. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "support_user_id")
    private User supportUser;

    /** The client who opened the ticket. Drives all ownership checks. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy;
}
