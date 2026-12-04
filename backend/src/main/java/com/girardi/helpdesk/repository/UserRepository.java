package com.girardi.helpdesk.repository;

import com.girardi.helpdesk.domain.User;
import com.girardi.helpdesk.domain.enums.AccountType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, UUID> {

    /**
     * Replaces {@code UserDao.findByUsername}, which wrapped the query in a
     * {@code catch (Exception)} that returned {@code Optional.empty()} — making a
     * database outage indistinguishable from a wrong username.
     */
    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    /** Replaces {@code UserDao.getAllClients}. */
    List<User> findByAccountTypeOrderByUsernameAsc(AccountType accountType);
}
