package com.girardi.helpdesk.web.dto;

import com.girardi.helpdesk.domain.Interaction;
import com.girardi.helpdesk.domain.Ticket;
import com.girardi.helpdesk.domain.enums.InteractionStatus;
import com.girardi.helpdesk.domain.enums.TicketStatus;
import com.girardi.helpdesk.repository.AttachmentMetadata;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public final class TicketDtos {

    private TicketDtos() {}

    public record CreateTicketRequest(
            @NotBlank @Size(min = 5, max = 150) String subject,
            @NotBlank @Size(min = 10, max = 5000) String description) {}

    public record UpdateStatusRequest(@NotNull TicketStatus status) {}

    public record CreateInteractionRequest(@NotBlank @Size(min = 1, max = 5000) String message) {}

    public record TicketResponse(
            UUID id,
            String subject,
            String description,
            TicketStatus status,
            String createdByUsername,
            UUID createdById,
            String supportUsername,
            Instant createdAt,
            Instant updatedAt) {

        public static TicketResponse from(Ticket ticket) {
            return new TicketResponse(
                    ticket.getId(),
                    ticket.getSubject(),
                    ticket.getDescription(),
                    ticket.getStatus(),
                    ticket.getCreatedBy().getUsername(),
                    ticket.getCreatedBy().getId(),
                    ticket.getSupportUser() == null ? null : ticket.getSupportUser().getUsername(),
                    ticket.getCreatedAt(),
                    ticket.getUpdatedAt());
        }
    }

    public record InteractionResponse(
            UUID id,
            String message,
            InteractionStatus status,
            String sentByUsername,
            boolean fromSupport,
            Instant createdAt) {

        public static InteractionResponse from(Interaction interaction) {
            return new InteractionResponse(
                    interaction.getId(),
                    interaction.getMessage(),
                    interaction.getStatus(),
                    interaction.getSentByUser().getUsername(),
                    interaction.getSentByUser().isAdmin(),
                    interaction.getCreatedAt());
        }
    }

    public record AttachmentResponse(
            UUID id,
            String filename,
            String contentType,
            long sizeBytes,
            String uploadedByUsername,
            Instant createdAt) {

        public static AttachmentResponse from(AttachmentMetadata metadata) {
            return new AttachmentResponse(
                    metadata.id(),
                    metadata.filename(),
                    metadata.contentType(),
                    metadata.sizeBytes(),
                    metadata.createdByUsername(),
                    metadata.createdAt());
        }
    }
}
