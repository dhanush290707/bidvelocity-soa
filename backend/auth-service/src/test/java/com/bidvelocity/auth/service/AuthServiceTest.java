package com.bidvelocity.auth.service;

import com.bidvelocity.auth.dto.RegisterRequest;
import com.bidvelocity.auth.entity.Role;
import com.bidvelocity.auth.entity.User;
import com.bidvelocity.auth.repository.UserRepository;
import com.bidvelocity.auth.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuthServiceTest {

    private final UserRepository users = mock(UserRepository.class);
    private final PasswordEncoder passwords = mock(PasswordEncoder.class);
    private final JwtUtil jwt = mock(JwtUtil.class);
    private final AuthService service = new AuthService(users, passwords, jwt);

    @Test
    void rejectsDuplicateUsername() {
        RegisterRequest request = new RegisterRequest("collector", "collector@example.com", "password123", Role.ROLE_BUYER);
        when(users.existsByUsername("collector")).thenReturn(true);

        ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> service.register(request));

        assertEquals(400, error.getStatusCode().value());
        verify(users, never()).save(any());
    }

    @Test
    void registersUserWithHashedPasswordAndJwt() {
        RegisterRequest request = new RegisterRequest("seller", "seller@example.com", "password123", Role.ROLE_SELLER);
        User saved = new User("seller", "seller@example.com", "encoded", Role.ROLE_SELLER);
        saved.setId(7L);
        when(passwords.encode("password123")).thenReturn("encoded");
        when(users.save(any(User.class))).thenReturn(saved);
        when(jwt.generateToken(saved)).thenReturn("signed-token");

        var response = service.register(request);

        assertEquals("signed-token", response.getToken());
        assertEquals(7L, response.getUserId());
        verify(passwords).encode("password123");
    }
}
