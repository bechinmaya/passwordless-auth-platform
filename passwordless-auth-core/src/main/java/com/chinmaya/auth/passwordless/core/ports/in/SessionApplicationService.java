package com.chinmaya.auth.passwordless.core.ports.in;

public interface SessionApplicationService {
    String refreshToken(String refreshToken);

    void logout(String refreshToken);
}

