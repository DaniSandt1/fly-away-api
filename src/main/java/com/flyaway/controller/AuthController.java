package com.flyaway.controller;

import com.flyaway.dto.AuthToken;
import com.flyaway.dto.LoginDTO;
import com.flyaway.model.User;
import com.flyaway.store.DataStore;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

@RestController
@RequestMapping("/auth")
public class AuthController {

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginDTO dto) {
        if (dto.email == null || dto.email.isBlank() || dto.password == null || dto.password.isBlank()) {
            return ResponseEntity.badRequest().body("Email and password are required");
        }

        User user = DataStore.users.values()
                .stream()
                .filter(u -> u.email.equals(dto.email))
                .findFirst()
                .orElse(null);

        if (user == null) {
            return ResponseEntity.badRequest().body("Unknown email");
        }

        if (!user.password.equals(dto.password)) {
            return ResponseEntity.badRequest().body("Wrong password");
        }

        String token = createFakeJwt(user.id);

        return ResponseEntity.ok(new AuthToken(token));
    }

    public static String createFakeJwt(Long userId) {
        String header = base64("{\"alg\":\"none\",\"typ\":\"JWT\"}");
        String payload = base64("{\"userId\":" + userId + "}");
        String signature = "signature";
        return header + "." + payload + "." + signature;
    }

    public static Long getUserIdFromToken(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            return null;
        }

        try {
            String token = authorization.substring(7);
            String[] parts = token.split("\\.");
            String payload = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);

            String number = payload.replaceAll("\\D+", "");
            return Long.parseLong(number);
        } catch (Exception e) {
            return null;
        }
    }

    private static String base64(String value) {
        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }
}