package com.example.customerservice.controller;

import com.example.customerservice.dto.CustomerLoginDTO;
import com.example.customerservice.dto.CustomerRequestDTO;
import com.example.customerservice.dto.CustomerResponseDTO;
import com.example.customerservice.service.CustomerService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/customers")
public class CustomerController {
    private static final String SESSION_CUSTOMER = "customerId";
    private final CustomerService customers;

    public CustomerController(CustomerService customers) {
        this.customers = customers;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public CustomerResponseDTO register(@Valid @RequestBody CustomerRequestDTO request) {
        return customers.register(request);
    }

    @GetMapping("/{id}")
    public CustomerResponseDTO getById(@PathVariable("id") long id) {
        return customers.getById(id);
    }

    @PutMapping("/{id}")
    public CustomerResponseDTO update(@PathVariable("id") long id, @Valid @RequestBody CustomerRequestDTO request,
                                      HttpServletRequest http) {
        requireOwner(id, http.getSession(false));
        return customers.update(id, request);
    }

    @PutMapping("/login")
    public CustomerResponseDTO login(@Valid @RequestBody CustomerLoginDTO request, HttpServletRequest http) {
        CustomerResponseDTO customer = customers.login(request);
        if (http.getSession(false) != null) {
            http.changeSessionId();
        }
        http.getSession().setAttribute(SESSION_CUSTOMER, customer.id());
        return customer;
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("id") long id, HttpServletRequest http) {
        HttpSession session = http.getSession(false);
        requireOwner(id, session);
        customers.delete(id);
        session.invalidate();
    }

    private void requireOwner(long id, HttpSession session) {
        if (session == null || !(session.getAttribute(SESSION_CUSTOMER) instanceof Long ownerId)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Vui lòng đăng nhập.");
        }
        if (ownerId != id) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bạn chỉ có thể thay đổi tài khoản của mình.");
        }
    }
}
