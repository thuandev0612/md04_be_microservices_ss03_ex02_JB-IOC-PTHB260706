package com.example.customerservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CustomerRequestDTO(
        @NotBlank @Size(max = 150) String fullName,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @JsonProperty(access = JsonProperty.Access.WRITE_ONLY) String password) {

    public CustomerRequestDTO {
        fullName = fullName == null ? null : fullName.strip();
        email = CustomerInput.normalizeEmail(email);
    }

    @JsonIgnore
    @AssertTrue(message = "Mật khẩu vượt quá giới hạn 72 byte UTF-8.")
    public boolean isPasswordWithinByteLimit() {
        return password == null || CustomerInput.fitsBcrypt(password);
    }
}
