package com.chinmaya.auth.passwordless.core.services;

import com.chinmaya.auth.passwordless.core.ports.in.SessionApplicationService;
import com.chinmaya.auth.passwordless.core.ports.out.SessionRepository;

public class SessionService implements SessionApplicationService {

    private final SessionRepository repository;

    public SessionService(SessionRepository repository) {
        this.repository = repository;
    }

    @Override
    public String refreshToken(String refreshToken) {
        return "";
    }

    @Override
    public void logout(String refreshToken) {

    }
}

