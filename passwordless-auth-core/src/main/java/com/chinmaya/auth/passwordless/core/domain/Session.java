package com.chinmaya.auth.passwordless.core.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

@Data
@Entity
@Table(name = "auth_session")
public class Session {
    private final UUID id;
    private final UUID userId;
    private final String refreshTokenHash;
    private final Instant expiresAt;
}
