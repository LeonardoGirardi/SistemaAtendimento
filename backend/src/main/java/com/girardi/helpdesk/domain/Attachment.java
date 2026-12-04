package com.girardi.helpdesk.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * A file attached to a ticket, stored inline as {@code bytea}.
 *
 * <p>Note the lack of {@code @Lob}: on PostgreSQL that maps a {@code byte[]} to a
 * large-object OID stored out of line, which needs manual cleanup and breaks
 * plain {@code bytea} columns. The Flyway schema declares {@code bytea} directly.
 */
@Getter
@Setter
@Entity
@Table(name = "ticket_attachments")
public class Attachment extends AuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ticket_id", nullable = false)
    private Ticket ticket;

    /** Set when the file rides along with a specific message rather than the ticket itself. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ticket_interaction_id")
    private Interaction ticketInteraction;

    @Column(name = "filename", nullable = false, length = 255)
    private String filename;

    @Column(name = "content_type", nullable = false, length = 100)
    private String contentType;

    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy;

    @Column(name = "file_data", nullable = false, columnDefinition = "bytea")
    private byte[] fileData;
}
