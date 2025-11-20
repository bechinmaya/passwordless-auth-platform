package com.chinmaya.auth.passwordless.core.ports.out;

import com.chinmaya.auth.passwordless.core.domain.WebAuthnCredential;

public interface WebAuthnCredentialRepository {
    void save(WebAuthnCredential credential);
}

