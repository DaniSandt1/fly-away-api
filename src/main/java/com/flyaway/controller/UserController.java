package com.flyaway.controller;

import com.flyaway.dto.NewIdDTO;
import com.flyaway.dto.RegisterUserDTO;
import com.flyaway.model.User;
import com.flyaway.store.DataStore;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/users")
public class UserController {

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody RegisterUserDTO dto) {
        if (isBlank(dto.firstName) || isBlank(dto.lastName) || isBlank(dto.email) || isBlank(dto.password)) {
            return ResponseEntity.badRequest().body("Missing fields");
        }

        if (!dto.email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            return ResponseEntity.badRequest().body("Invalid email");
        }

        if (!dto.firstName.matches(".*[A-Z].*")) {
            return ResponseEntity.badRequest().body("Invalid first name");
        }

        if (!dto.lastName.matches(".*[A-Z].*")) {
            return ResponseEntity.badRequest().body("Invalid last name");
        }

        if (!dto.password.matches("^(?=.*[A-Za-z])(?=.*\\d).{8,}$")) {
            return ResponseEntity.badRequest().body("Invalid password");
        }
        boolean exists = DataStore.users.values()
                .stream()
                .anyMatch(u -> u.email.equalsIgnoreCase(dto.email));

        if (exists) {
            return ResponseEntity.badRequest().body("Email already exists");
        }

        User user = new User();
        user.id = DataStore.userId.getAndIncrement();
        user.firstName = dto.firstName;
        user.lastName = dto.lastName;
        user.email = dto.email;
        user.password = dto.password;

        DataStore.users.put(user.id, user);

        return ResponseEntity.status(201).body(new NewIdDTO(user.id));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getById(@PathVariable Long id) {
        User user = DataStore.users.get(id);

        if (user == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(user);
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}