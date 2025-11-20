package com.chinmaya.auth.passwordless.core.util;

import java.security.SecureRandom;

public class RandomGenerator {
    private static final SecureRandom secureRandom = new SecureRandom();

    public static int generateOtp() {
        return 100000 + secureRandom.nextInt(900000);
    }
}
