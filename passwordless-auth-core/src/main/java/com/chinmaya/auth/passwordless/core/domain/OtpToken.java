package com.chinmaya.auth.passwordless.core.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

@Data
@Entity
@Table(name = "auth_otp_token")
public class OtpToken {
    private final UUID id;
    private final UUID userId;
    private final String otpHash;
    private final Instant expiresAt;
    private final int attempts;
}
