package com.example.customerservice.service;

import com.example.customerservice.dto.CustomerLoginDTO;
import com.example.customerservice.dto.CustomerRequestDTO;
import com.example.customerservice.dto.CustomerResponseDTO;
import com.example.customerservice.entity.Customer;
import com.example.customerservice.exception.CustomerNotFoundException;
import com.example.customerservice.exception.InvalidCredentialsException;
import com.example.customerservice.repository.CustomerRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerService {
    private final CustomerRepository customers;
    private final PasswordEncoder passwords;

    public CustomerService(CustomerRepository customers, PasswordEncoder passwords) {
        this.customers = customers;
        this.passwords = passwords;
    }

    @Transactional
    public CustomerResponseDTO register(CustomerRequestDTO request) {
        Customer customer = new Customer(request.fullName(), request.email(), passwords.encode(request.password()));
        return CustomerResponseDTO.from(customers.saveAndFlush(customer));
    }

    @Transactional(readOnly = true)
    public CustomerResponseDTO getById(long id) {
        return CustomerResponseDTO.from(requireCustomer(id));
    }

    @Transactional
    public CustomerResponseDTO update(long id, CustomerRequestDTO request) {
        Customer customer = requireCustomer(id);
        customer.update(request.fullName(), request.email(), passwords.encode(request.password()));
        customers.flush();
        return CustomerResponseDTO.from(customer);
    }

    @Transactional(readOnly = true)
    public CustomerResponseDTO login(CustomerLoginDTO request) {
        if (!request.passwordFitsBcrypt()) {
            throw new InvalidCredentialsException();
        }
        Customer customer = customers.findByEmail(request.email()).orElseThrow(InvalidCredentialsException::new);
        if (!passwords.matches(request.password(), customer.passwordHash())) {
            throw new InvalidCredentialsException();
        }
        return CustomerResponseDTO.from(customer);
    }

    @Transactional
    public void delete(long id) {
        customers.delete(requireCustomer(id));
    }

    private Customer requireCustomer(long id) {
        return customers.findById(id).orElseThrow(() -> new CustomerNotFoundException(id));
    }
}
