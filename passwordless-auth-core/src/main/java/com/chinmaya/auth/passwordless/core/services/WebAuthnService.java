package com.chinmaya.auth.passwordless.core.services;

import com.chinmaya.auth.passwordless.core.ports.in.WebAuthnApplicationService;
import com.chinmaya.auth.passwordless.core.ports.out.WebAuthnCredentialRepository;

public class WebAuthnService implements WebAuthnApplicationService {

    private final WebAuthnCredentialRepository webAuthnCredentialRepository;

    public WebAuthnService(WebAuthnCredentialRepository webAuthnCredentialRepository) {
        this.webAuthnCredentialRepository = webAuthnCredentialRepository;
    }

    @Override
    public byte[] beginRegistration(String email) {
        return new byte[0];
    }

    @Override
    public boolean completeRegistration(String email, byte[] attestationResponse) {
        return false;
    }
}
