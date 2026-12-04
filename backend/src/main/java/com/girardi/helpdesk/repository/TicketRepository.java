package com.girardi.helpdesk.repository;

import com.girardi.helpdesk.domain.Ticket;
import com.girardi.helpdesk.domain.enums.TicketStatus;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface TicketRepository extends JpaRepository<Ticket, UUID> {

    /**
     * Single-ticket load with both user associations fetched.
     *
     * <p>Needed because {@code spring.jpa.open-in-view} is false: a bare
     * {@code findById} leaves {@code createdBy} as a proxy, and mapping the entity
     * to a DTO after the transaction closes would throw
     * {@code LazyInitializationException}.
     */
    @Query("""
            select t from Ticket t
              join fetch t.createdBy
              left join fetch t.supportUser
             where t.id = :id
            """)
    Optional<Ticket> findByIdWithUsers(UUID id);

    /**
     * Admin ticket list. {@code join fetch} avoids the N+1 the desktop version
     * incurred by lazily touching {@code createdBy} once per row while rendering.
     */
    @Query("""
            select t from Ticket t
              join fetch t.createdBy
              left join fetch t.supportUser
             order by t.createdAt desc
            """)
    List<Ticket> findAllWithUsers();

    @Query("""
            select t from Ticket t
              join fetch t.createdBy
              left join fetch t.supportUser
             where t.status in :statuses
             order by t.createdAt desc
            """)
    List<Ticket> findByStatusInWithUsers(Collection<TicketStatus> statuses);

    /** Replaces {@code TicketDao.findByUserId}. */
    @Query("""
            select t from Ticket t
              join fetch t.createdBy
              left join fetch t.supportUser
             where t.createdBy.id = :userId
             order by t.createdAt desc
            """)
    List<Ticket> findByCreatedById(UUID userId);

    @Query("""
            select t from Ticket t
              join fetch t.createdBy
              left join fetch t.supportUser
             where t.createdBy.id = :userId and t.status in :statuses
             order by t.createdAt desc
            """)
    List<Ticket> findByCreatedByIdAndStatusIn(UUID userId, Collection<TicketStatus> statuses);
}
