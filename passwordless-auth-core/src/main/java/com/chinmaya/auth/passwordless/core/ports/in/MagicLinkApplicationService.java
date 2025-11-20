package com.chinmaya.auth.passwordless.core.ports.in;

public interface MagicLinkApplicationService {
    void sendMagicLink(String email);
    boolean verifyMagicLink(String token);
}

