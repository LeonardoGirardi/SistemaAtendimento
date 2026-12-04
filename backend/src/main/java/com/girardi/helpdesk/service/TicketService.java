package com.girardi.helpdesk.service;

import com.girardi.helpdesk.domain.Attachment;
import com.girardi.helpdesk.domain.Interaction;
import com.girardi.helpdesk.domain.Ticket;
import com.girardi.helpdesk.domain.User;
import com.girardi.helpdesk.domain.enums.InteractionStatus;
import com.girardi.helpdesk.domain.enums.TicketStatus;
import com.girardi.helpdesk.exception.BusinessException;
import com.girardi.helpdesk.exception.ResourceNotFoundException;
import com.girardi.helpdesk.exception.UnauthorizedAccessException;
import com.girardi.helpdesk.repository.AttachmentMetadata;
import com.girardi.helpdesk.repository.AttachmentRepository;
import com.girardi.helpdesk.repository.InteractionRepository;
import com.girardi.helpdesk.repository.TicketRepository;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Ticket lifecycle, conversation thread and attachments.
 *
 * <p>Business rules are carried over from the desktop {@code TicketService}
 * unchanged. What is new is that every read and write takes the acting {@link User}
 * and enforces ownership: the desktop app relied on opening a different screen per
 * role, so any client who could name a ticket id could act on it.
 */
@Service
@Transactional(readOnly = true)
public class TicketService {

    /** Largest attachment accepted, matching the multipart limit in application.yml. */
    private static final long MAX_ATTACHMENT_BYTES = 10L * 1024 * 1024;

    private final TicketRepository ticketRepository;
    private final InteractionRepository interactionRepository;
    private final AttachmentRepository attachmentRepository;

    public TicketService(
            TicketRepository ticketRepository,
            InteractionRepository interactionRepository,
            AttachmentRepository attachmentRepository) {
        this.ticketRepository = ticketRepository;
        this.interactionRepository = interactionRepository;
        this.attachmentRepository = attachmentRepository;
    }

    // ---------------------------------------------------------------- queries

    /**
     * Admins see every ticket, clients only their own. Replaces the desktop pair
     * {@code getAllTickets} / {@code getTicketsByUserId} plus the four separate
     * "opened"/"closed" screens, which are now a status filter.
     */
    public List<Ticket> findVisibleTo(User actor, Collection<TicketStatus> statusFilter) {
        boolean filtered = statusFilter != null && !statusFilter.isEmpty();
        if (actor.isAdmin()) {
            return filtered
                    ? ticketRepository.findByStatusInWithUsers(statusFilter)
                    : ticketRepository.findAllWithUsers();
        }
        return filtered
                ? ticketRepository.findByCreatedByIdAndStatusIn(actor.getId(), statusFilter)
                : ticketRepository.findByCreatedById(actor.getId());
    }

    /** Loads a ticket the actor is allowed to see, or fails with 404/403. */
    public Ticket findAccessible(UUID ticketId, User actor) {
        Ticket ticket = ticketRepository
                .findByIdWithUsers(ticketId)
                .orElseThrow(() -> ResourceNotFoundException.of("Ticket", ticketId));
        requireAccess(ticket, actor);
        return ticket;
    }

    public List<Interaction> findInteractions(UUID ticketId, User actor) {
        findAccessible(ticketId, actor);
        return interactionRepository.findByTicketIdOrderByCreatedAt(ticketId);
    }

    public List<AttachmentMetadata> findAttachments(UUID ticketId, User actor) {
        findAccessible(ticketId, actor);
        return attachmentRepository.findMetadataByTicketId(ticketId);
    }

    /** Full attachment including bytes, for the download endpoint. */
    public Attachment findAttachmentForDownload(UUID attachmentId, User actor) {
        Attachment attachment = attachmentRepository
                .findById(attachmentId)
                .orElseThrow(() -> ResourceNotFoundException.of("Attachment", attachmentId));
        // Touched inside the transaction, so the lazy ticket/owner resolve here.
        requireAccess(attachment.getTicket(), actor);
        return attachment;
    }

    // ---------------------------------------------------------------- commands

    @Transactional
    public Ticket create(String subject, String description, User author) {
        Ticket ticket = new Ticket();
        ticket.setSubject(subject.trim());
        ticket.setDescription(description.trim());
        ticket.setStatus(TicketStatus.OPEN);
        ticket.setCreatedBy(author);
        return ticketRepository.save(ticket);
    }

    /** Admin-only transition. The controller enforces the role; this guards the data. */
    @Transactional
    public Ticket updateStatus(UUID ticketId, TicketStatus newStatus, User actor) {
        if (!actor.isAdmin()) {
            throw new UnauthorizedAccessException("Only support agents can change a ticket's status");
        }
        Ticket ticket = ticketRepository
                .findByIdWithUsers(ticketId)
                .orElseThrow(() -> ResourceNotFoundException.of("Ticket", ticketId));

        ticket.setStatus(newStatus);
        ticket.setUpdatedBy(actor.getId());
        // First agent to act on the ticket takes ownership of it.
        if (ticket.getSupportUser() == null && newStatus != TicketStatus.OPEN) {
            ticket.setSupportUser(actor);
        }
        return ticket;
    }

    /**
     * Appends a message to the thread.
     *
     * <p>Preserves the desktop rule that a {@code CLOSED} or {@code CANCELLED}
     * ticket accepts no further interaction, and that a missing status defaults to
     * {@code SENT}.
     */
    @Transactional
    public Interaction addInteraction(UUID ticketId, String message, User actor) {
        Ticket ticket = findAccessible(ticketId, actor);

        if (ticket.getStatus().isTerminal()) {
            throw new BusinessException("Cannot add interaction to a " + ticket.getStatus() + " ticket");
        }

        Interaction interaction = new Interaction();
        interaction.setTicket(ticket);
        interaction.setSentByUser(actor);
        interaction.setMessage(message.trim());
        interaction.setStatus(InteractionStatus.SENT);

        // An agent replying to a new ticket moves it into progress and claims it.
        if (actor.isAdmin()) {
            if (ticket.getSupportUser() == null) {
                ticket.setSupportUser(actor);
            }
            if (ticket.getStatus() == TicketStatus.OPEN) {
                ticket.setStatus(TicketStatus.IN_PROGRESS);
            }
        }
        return interactionRepository.save(interaction);
    }

    @Transactional
    public Attachment addAttachment(
            UUID ticketId, String filename, String contentType, byte[] data, User actor) {
        Ticket ticket = findAccessible(ticketId, actor);

        if (ticket.getStatus().isTerminal()) {
            throw new BusinessException("Cannot attach files to a " + ticket.getStatus() + " ticket");
        }
        if (data == null || data.length == 0) {
            throw new BusinessException("Attachment is empty");
        }
        if (data.length > MAX_ATTACHMENT_BYTES) {
            throw new BusinessException("Attachment exceeds the 10 MB limit");
        }

        Attachment attachment = new Attachment();
        attachment.setTicket(ticket);
        attachment.setFilename(sanitizeFilename(filename));
        attachment.setContentType(contentType == null ? "application/octet-stream" : contentType);
        attachment.setSizeBytes(data.length);
        attachment.setFileData(data);
        attachment.setCreatedBy(actor);
        return attachmentRepository.save(attachment);
    }

    // ---------------------------------------------------------------- helpers

    /** A client may only reach tickets it opened; an admin may reach all of them. */
    private void requireAccess(Ticket ticket, User actor) {
        if (actor.isAdmin()) {
            return;
        }
        if (!ticket.getCreatedBy().getId().equals(actor.getId())) {
            throw new UnauthorizedAccessException("You do not have access to this ticket");
        }
    }

    /** Strips any path component so an uploaded name cannot traverse directories. */
    private static String sanitizeFilename(String filename) {
        if (filename == null || filename.isBlank()) {
            return "attachment";
        }
        String name = filename.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1);
        return name.isBlank() ? "attachment" : name;
    }
}
