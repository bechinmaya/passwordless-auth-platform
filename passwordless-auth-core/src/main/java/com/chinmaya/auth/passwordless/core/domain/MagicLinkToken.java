package com.chinmaya.auth.passwordless.core.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

@Data
@Entity
@Table(name = "auth_magic_link_token")
public class MagicLinkToken {
    private final UUID id;
    private final UUID userId;
    private final String linkHash;
    private final Instant expiresAt;
}
