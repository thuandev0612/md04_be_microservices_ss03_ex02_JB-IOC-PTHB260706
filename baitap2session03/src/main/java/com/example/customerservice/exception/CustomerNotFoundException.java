package com.example.customerservice.exception;

public class CustomerNotFoundException extends RuntimeException {
    public CustomerNotFoundException(long id) {
        super("Khách hàng với ID " + id + " không tồn tại!");
    }
}
