package com.chinmaya.auth.passwordless.core.services;

import com.chinmaya.auth.passwordless.core.ports.in.MagicLinkApplicationService;
import com.chinmaya.auth.passwordless.core.ports.out.MagicLinkRepository;

public class MagicLinkService implements MagicLinkApplicationService {

    private final MagicLinkRepository repository;

    public MagicLinkService(MagicLinkRepository repository) {
        this.repository = repository;
    }

    @Override
    public void sendMagicLink(String email) {

    }

    @Override
    public boolean verifyMagicLink(String token) {
        return false;
    }
}

