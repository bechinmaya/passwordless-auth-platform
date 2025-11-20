package com.chinmaya.auth.passwordless.core.ports.in;

public interface WebAuthnApplicationService {
    byte[] beginRegistration(String email);
    boolean completeRegistration(String email, byte[] attestationResponse);
}

