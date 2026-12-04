package com.girardi.helpdesk.web.controller;

import com.girardi.helpdesk.domain.Attachment;
import com.girardi.helpdesk.domain.User;
import com.girardi.helpdesk.exception.BusinessException;
import com.girardi.helpdesk.security.CurrentUserService;
import com.girardi.helpdesk.service.TicketService;
import com.girardi.helpdesk.web.dto.TicketDtos.AttachmentResponse;
import com.girardi.helpdesk.web.dto.TicketDtos.CreateInteractionRequest;
import com.girardi.helpdesk.web.dto.TicketDtos.CreateTicketRequest;
import com.girardi.helpdesk.web.dto.TicketDtos.InteractionResponse;
import com.girardi.helpdesk.web.dto.TicketDtos.TicketResponse;
import com.girardi.helpdesk.web.dto.TicketDtos.UpdateStatusRequest;
import com.girardi.helpdesk.domain.enums.TicketStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.io.IOException;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "Tickets", description = "Support tickets, their conversation thread and attachments")
@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketService ticketService;
    private final CurrentUserService currentUserService;

    public TicketController(TicketService ticketService, CurrentUserService currentUserService) {
        this.ticketService = ticketService;
        this.currentUserService = currentUserService;
    }

    @Operation(summary = "List tickets: all of them for an agent, only your own as a client")
    @GetMapping
    public List<TicketResponse> list(
            @RequestParam(required = false) Set<TicketStatus> status, Authentication authentication) {
        User actor = currentUserService.require(authentication);
        return ticketService.findVisibleTo(actor, status).stream()
                .map(TicketResponse::from)
                .toList();
    }

    @Operation(summary = "Open a new ticket")
    @PostMapping
    public ResponseEntity<TicketResponse> create(
            @Valid @RequestBody CreateTicketRequest request, Authentication authentication) {
        User actor = currentUserService.require(authentication);
        var ticket = ticketService.create(request.subject(), request.description(), actor);
        return ResponseEntity.status(HttpStatus.CREATED).body(TicketResponse.from(ticket));
    }

    @Operation(summary = "Fetch a single ticket")
    @GetMapping("/{id}")
    public TicketResponse get(@PathVariable UUID id, Authentication authentication) {
        User actor = currentUserService.require(authentication);
        return TicketResponse.from(ticketService.findAccessible(id, actor));
    }

    @Operation(summary = "Change a ticket's status (agents only)")
    @PatchMapping("/{id}/status")
    public TicketResponse updateStatus(
            @PathVariable UUID id, @Valid @RequestBody UpdateStatusRequest request, Authentication authentication) {
        User actor = currentUserService.require(authentication);
        return TicketResponse.from(ticketService.updateStatus(id, request.status(), actor));
    }

    @Operation(summary = "Read the conversation thread")
    @GetMapping("/{id}/interactions")
    public List<InteractionResponse> interactions(@PathVariable UUID id, Authentication authentication) {
        User actor = currentUserService.require(authentication);
        return ticketService.findInteractions(id, actor).stream()
                .map(InteractionResponse::from)
                .toList();
    }

    @Operation(summary = "Post a message to the thread")
    @PostMapping("/{id}/interactions")
    public ResponseEntity<InteractionResponse> addInteraction(
            @PathVariable UUID id,
            @Valid @RequestBody CreateInteractionRequest request,
            Authentication authentication) {
        User actor = currentUserService.require(authentication);
        var interaction = ticketService.addInteraction(id, request.message(), actor);
        return ResponseEntity.status(HttpStatus.CREATED).body(InteractionResponse.from(interaction));
    }

    @Operation(summary = "List a ticket's attachments (metadata only)")
    @GetMapping("/{id}/attachments")
    public List<AttachmentResponse> attachments(@PathVariable UUID id, Authentication authentication) {
        User actor = currentUserService.require(authentication);
        return ticketService.findAttachments(id, actor).stream()
                .map(AttachmentResponse::from)
                .toList();
    }

    @Operation(summary = "Upload a file to a ticket")
    @PostMapping(path = "/{id}/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<AttachmentResponse> upload(
            @PathVariable UUID id, @RequestParam("file") MultipartFile file, Authentication authentication) {
        User actor = currentUserService.require(authentication);
        if (file.isEmpty()) {
            throw new BusinessException("No file was uploaded");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new BusinessException("Could not read the uploaded file");
        }

        Attachment saved = ticketService.addAttachment(
                id, file.getOriginalFilename(), file.getContentType(), bytes, actor);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new AttachmentResponse(
                        saved.getId(),
                        saved.getFilename(),
                        saved.getContentType(),
                        saved.getSizeBytes(),
                        actor.getUsername(),
                        saved.getCreatedAt()));
    }
}
