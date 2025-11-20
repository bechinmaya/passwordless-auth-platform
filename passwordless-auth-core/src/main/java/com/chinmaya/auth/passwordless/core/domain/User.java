package com.chinmaya.auth.passwordless.core.domain;

import com.chinmaya.auth.passwordless.core.domain.enums.UserStatus;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Data;

import java.util.UUID;

@Data
@Entity
@Table(name = "auth_user")
public class User {
    private final UUID id;
    private String email;
    private String phone;
    private UserStatus status;
}
