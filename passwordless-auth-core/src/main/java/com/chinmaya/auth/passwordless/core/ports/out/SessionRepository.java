package com.chinmaya.auth.passwordless.core.ports.out;

import com.chinmaya.auth.passwordless.core.domain.Session;

public interface SessionRepository {
    void save(Session session);
    void invalidate(String sessionId);
}

