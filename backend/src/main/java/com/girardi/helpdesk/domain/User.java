package com.girardi.helpdesk.domain;

import com.girardi.helpdesk.domain.enums.AccountType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/** An account, either a support agent (ADMIN) or a customer (CLIENT). */
@Getter
@Setter
@Entity
@Table(name = "users")
public class User extends AuditableEntity {

    @Column(name = "username", nullable = false, unique = true, length = 60)
    private String username;

    /** BCrypt hash. Never exposed through the API. */
    @Column(name = "password", nullable = false, length = 100)
    private String password;

    @Column(name = "email", nullable = false, unique = true, length = 255)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(name = "acctype", nullable = false, length = 20)
    private AccountType accountType;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    @Column(name = "created_by")
    private UUID createdBy;

    public boolean isAdmin() {
        return accountType == AccountType.ADMIN;
    }
}
