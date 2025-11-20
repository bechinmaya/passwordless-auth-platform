package com.chinmaya.auth.passwordless.core.domain;


import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Data;

import java.util.UUID;

@Data
@Entity
@Table(name = "auth_web_authn_credentials")
public class WebAuthnCredential {
    private final UUID id;
    private final UUID userId;
    private final byte[] publicKey;
    private final byte[] credentialId;
}
