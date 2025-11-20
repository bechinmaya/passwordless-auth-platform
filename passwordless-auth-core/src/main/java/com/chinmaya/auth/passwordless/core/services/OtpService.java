package com.chinmaya.auth.passwordless.core.services;

import com.chinmaya.auth.passwordless.core.ports.in.OtpApplicationService;
import com.chinmaya.auth.passwordless.core.ports.out.OtpRepository;

public class OtpService implements OtpApplicationService {

    private final OtpRepository otpRepo;

    public OtpService(OtpRepository otpRepo) {
        this.otpRepo = otpRepo;
    }

    @Override
    public void sendOtp(String emailOrPhone) {

    }

    @Override
    public boolean verifyOtp(String emailOrPhone, String otp) {
        return false;
    }
}

