package com.chinmaya.auth.passwordless.core.ports.out;

import com.chinmaya.auth.passwordless.core.domain.User;

import java.util.Optional;

public interface UserRepository {
    Optional<User> findByEmail(String email);
    Optional<User> findByPhone(String phone);
    User save(User user);
}

