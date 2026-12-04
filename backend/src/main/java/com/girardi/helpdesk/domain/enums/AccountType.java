package com.girardi.helpdesk.domain.enums;

/** Role of an account. Mapped to Spring Security authorities as ROLE_ADMIN / ROLE_CLIENT. */
public enum AccountType {
    ADMIN,
    CLIENT
}
