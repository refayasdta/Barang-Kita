package com.barangkita.barang_kita.controller;

import com.barangkita.barang_kita.dto.AuthRequest;
import com.barangkita.barang_kita.dto.AuthResponse;
import com.barangkita.barang_kita.entity.Admin;
import com.barangkita.barang_kita.entity.User;
import com.barangkita.barang_kita.repository.AkunRepository;
import com.barangkita.barang_kita.security.ApiRateLimiter;
import com.barangkita.barang_kita.security.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuthControllerTest {

    private AkunRepository akunRepository;
    private JwtUtil jwtUtil;
    private PasswordEncoder passwordEncoder;
    private AuthController authController;

    @BeforeEach
    void setUp() {
        akunRepository = mock(AkunRepository.class);
        jwtUtil = mock(JwtUtil.class);
        passwordEncoder = new BCryptPasswordEncoder();
        authController = new AuthController();

        ReflectionTestUtils.setField(authController, "akunRepository", akunRepository);
        ReflectionTestUtils.setField(authController, "jwtUtil", jwtUtil);
        ReflectionTestUtils.setField(authController, "passwordEncoder", passwordEncoder);
    }

    @Test
    void registerRejectsWeakPasswordAndDoesNotSave() {
        User newUser = new User();
        newUser.setNama("Budi");
        newUser.setEmail("budi@example.com");
        newUser.setPassword("password123");

        when(akunRepository.findByEmail("budi@example.com")).thenReturn(Optional.empty());

        ResponseEntity<?> response = authController.register(newUser);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        String body = assertInstanceOf(String.class, response.getBody());
        assertTrue(body.contains("huruf besar"));
        assertTrue(body.contains("karakter spesial"));
        verify(akunRepository, never()).save(any());
    }

    @Test
    void registerAcceptsStrongPasswordAndHashesIt() {
        User newUser = new User();
        newUser.setNama("Siti");
        newUser.setEmail("siti@example.com");
        newUser.setPassword("BarangKita#2026");

        when(akunRepository.findByEmail("siti@example.com")).thenReturn(Optional.empty());

        ResponseEntity<?> response = authController.register(newUser);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(passwordEncoder.matches("BarangKita#2026", newUser.getPassword()));
        assertEquals("User", newUser.getRole());
        verify(akunRepository, times(1)).save(newUser);
    }

    @Test
    void registerAdminRejectsWeakPassword() {
        Admin newAdmin = new Admin();
        newAdmin.setUsername("admin2");
        newAdmin.setEmail("admin2@example.com");
        newAdmin.setPassword("123456");

        when(akunRepository.findByEmail("admin2@example.com")).thenReturn(Optional.empty());

        ResponseEntity<?> response = authController.registerAdmin(newAdmin);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        verify(akunRepository, never()).save(any());
    }

    @Test
    void existingAccountWithLegacyWeakPasswordCanStillLogin() {
        User existingUser = new User();
        existingUser.setId_akun(7);
        existingUser.setEmail("legacy@example.com");
        existingUser.setRole("User");
        existingUser.setPassword(passwordEncoder.encode("12345"));

        when(akunRepository.findByEmail("legacy@example.com")).thenReturn(Optional.of(existingUser));
        when(jwtUtil.generateToken("legacy@example.com", "User", 7)).thenReturn("mock-jwt-token");

        AuthRequest loginRequest = new AuthRequest();
        loginRequest.setEmail("legacy@example.com");
        loginRequest.setPassword("12345");

        ResponseEntity<?> response = authController.login(loginRequest);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        AuthResponse body = assertInstanceOf(AuthResponse.class, response.getBody());
        assertEquals("mock-jwt-token", body.getToken());
        assertEquals("User", body.getRole());
    }

    @Test
    void loginLocksOutAccountAfterRepeatedFailedAttempts() {
        ApiRateLimiter limiter = new ApiRateLimiter(
                Clock.fixed(Instant.parse("2026-05-01T00:00:00Z"), ZoneId.of("UTC")),
                10, 5, 30, 120, 3, Duration.ofMinutes(5)
        );
        ReflectionTestUtils.setField(authController, "apiRateLimiter", limiter);

        User user = new User();
        user.setId_akun(9);
        user.setEmail("victim@example.com");
        user.setRole("User");
        user.setPassword(passwordEncoder.encode("StrongPass1!"));
        when(akunRepository.findByEmail("victim@example.com")).thenReturn(Optional.of(user));

        AuthRequest badReq = new AuthRequest();
        badReq.setEmail("victim@example.com");
        badReq.setPassword("wrong-pass");

        assertEquals(HttpStatus.UNAUTHORIZED, authController.login(badReq).getStatusCode());
        assertEquals(HttpStatus.UNAUTHORIZED, authController.login(badReq).getStatusCode());

        // 3rd consecutive failure triggers 429 lockout
        ResponseEntity<?> lockedResp = authController.login(badReq);
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, lockedResp.getStatusCode());
        assertEquals("300", lockedResp.getHeaders().getFirst("Retry-After"));
        Map<?, ?> body = assertInstanceOf(Map.class, lockedResp.getBody());
        assertEquals("LOGIN_LOCKED", body.get("code"));

        // Even with the right password during lockout, still blocked with 429
        AuthRequest goodReq = new AuthRequest();
        goodReq.setEmail("victim@example.com");
        goodReq.setPassword("StrongPass1!");
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, authController.login(goodReq).getStatusCode());
    }
}
