package com.girardi.helpdesk.repository;

import java.time.Instant;
import java.util.UUID;

/**
 * Attachment row without its {@code file_data} blob, so listing a ticket's files
 * never loads the bytes. Top-level rather than nested because Hibernate's JPQL
 * constructor expressions resolve nested classes inconsistently.
 */
public record AttachmentMetadata(
        UUID id,
        String filename,
        String contentType,
        long sizeBytes,
        Instant createdAt,
        String createdByUsername) {}
