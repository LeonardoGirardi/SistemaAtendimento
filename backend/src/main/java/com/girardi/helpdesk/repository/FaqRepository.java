package com.girardi.helpdesk.repository;

import com.girardi.helpdesk.domain.Faq;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface FaqRepository extends JpaRepository<Faq, UUID> {

    /** Replaces {@code FaqDao.findAll}. */
    @Query("select f from Faq f join fetch f.createdBy order by f.createdAt desc")
    List<Faq> findAllWithAuthor();
}
