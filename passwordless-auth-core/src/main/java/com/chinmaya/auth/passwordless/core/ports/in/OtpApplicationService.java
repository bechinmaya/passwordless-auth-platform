package com.chinmaya.auth.passwordless.core.ports.in;

public interface OtpApplicationService {
    void sendOtp(String emailOrPhone);
    boolean verifyOtp(String emailOrPhone, String otp);
}
