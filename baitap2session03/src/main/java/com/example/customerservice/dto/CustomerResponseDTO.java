package com.example.customerservice.dto;

import com.example.customerservice.entity.Customer;

public record CustomerResponseDTO(Long id, String fullName, String email) {
    public static CustomerResponseDTO from(Customer customer) {
        return new CustomerResponseDTO(customer.getId(), customer.getFullName(), customer.getEmail());
    }
}
