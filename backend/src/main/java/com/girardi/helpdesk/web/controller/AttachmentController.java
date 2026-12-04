package com.girardi.helpdesk.web.controller;

import com.girardi.helpdesk.domain.Attachment;
import com.girardi.helpdesk.domain.User;
import com.girardi.helpdesk.security.CurrentUserService;
import com.girardi.helpdesk.service.TicketService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Serves attachment bytes. Replaces the desktop WebView that rendered PDFs in-process. */
@Tag(name = "Attachments", description = "Download files attached to a ticket")
@RestController
@RequestMapping("/api/attachments")
public class AttachmentController {

    private final TicketService ticketService;
    private final CurrentUserService currentUserService;

    public AttachmentController(TicketService ticketService, CurrentUserService currentUserService) {
        this.ticketService = ticketService;
        this.currentUserService = currentUserService;
    }

    @Operation(summary = "Download an attachment; access follows the parent ticket's rules")
    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable UUID id, Authentication authentication) {
        User actor = currentUserService.require(authentication);
        Attachment attachment = ticketService.findAttachmentForDownload(id, actor);

        // Inline so browsers can preview PDFs and images. The filename is
        // percent-encoded so non-ASCII names survive the header.
        ContentDisposition disposition = ContentDisposition.inline()
                .filename(URLEncoder.encode(attachment.getFilename(), StandardCharsets.UTF_8).replace("+", "%20"))
                .build();

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(MediaType.parseMediaType(attachment.getContentType()))
                .contentLength(attachment.getSizeBytes())
                .body(new ByteArrayResource(attachment.getFileData()));
    }
}
