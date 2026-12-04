package com.girardi.helpdesk.repository;

import com.girardi.helpdesk.domain.Attachment;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AttachmentRepository extends JpaRepository<Attachment, UUID> {

    /**
     * Metadata only — deliberately avoids selecting {@code file_data} so listing a
     * ticket's attachments does not pull every blob into memory.
     */
    @Query("""
            select new com.girardi.helpdesk.repository.AttachmentMetadata(
                       a.id, a.filename, a.contentType, a.sizeBytes, a.createdAt, a.createdBy.username)
              from Attachment a
             where a.ticket.id = :ticketId
             order by a.createdAt asc
            """)
    List<AttachmentMetadata> findMetadataByTicketId(UUID ticketId);
}
