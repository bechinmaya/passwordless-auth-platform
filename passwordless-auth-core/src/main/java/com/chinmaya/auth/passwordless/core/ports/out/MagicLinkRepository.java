package com.chinmaya.auth.passwordless.core.ports.out;

import com.chinmaya.auth.passwordless.core.domain.MagicLinkToken;

public interface MagicLinkRepository {
    void save(MagicLinkToken token);
    MagicLinkToken findByHash(String hash);
}

