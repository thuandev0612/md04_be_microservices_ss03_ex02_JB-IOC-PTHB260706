package com.example.customerservice.dto;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

final class CustomerInput {
    private CustomerInput() {
    }

    static String normalizeEmail(String email) {
        return email == null ? null : email.strip().toLowerCase(Locale.ROOT);
    }

    static boolean fitsBcrypt(String password) {
        return password != null && password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
}
