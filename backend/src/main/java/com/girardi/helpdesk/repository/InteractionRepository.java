package com.girardi.helpdesk.repository;

import com.girardi.helpdesk.domain.Interaction;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface InteractionRepository extends JpaRepository<Interaction, UUID> {

    /** Replaces {@code TicketInteractionDao.findByTicketId}; ordered so the thread reads chronologically. */
    @Query("""
            select i from Interaction i
              join fetch i.sentByUser
             where i.ticket.id = :ticketId
             order by i.createdAt asc
            """)
    List<Interaction> findByTicketIdOrderByCreatedAt(UUID ticketId);
}
