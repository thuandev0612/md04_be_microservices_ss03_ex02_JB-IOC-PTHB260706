package com.example.customerservice.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CustomerLoginDTO(
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @JsonProperty(access = JsonProperty.Access.WRITE_ONLY) String password) {

    public CustomerLoginDTO {
        email = CustomerInput.normalizeEmail(email);
    }

    public boolean passwordFitsBcrypt() {
        return CustomerInput.fitsBcrypt(password);
    }
}
