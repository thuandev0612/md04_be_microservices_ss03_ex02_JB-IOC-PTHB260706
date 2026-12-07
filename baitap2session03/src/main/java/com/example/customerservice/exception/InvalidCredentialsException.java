package com.example.customerservice.exception;

public class InvalidCredentialsException extends RuntimeException {
    public InvalidCredentialsException() {
        super("email or password incorrect");
    }
}
