package com.chinmaya.auth.passwordless.core.ports.out;

import com.chinmaya.auth.passwordless.core.domain.OtpToken;

public interface OtpRepository {
    void save(OtpToken otp);
    OtpToken findValidToken(String emailOrPhone);
}
