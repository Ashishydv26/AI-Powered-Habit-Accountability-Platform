package com.example.habitai.controller;

import com.example.habitai.config.JwtUtil;
import com.example.habitai.dto.AuthRequest;
import com.example.habitai.dto.AuthResponse;
import com.example.habitai.dto.SignupRequest;
import com.example.habitai.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService userService;
    private final JwtUtil jwtUtil;
    private final AuthenticationManager authenticationManager;
    private final UserDetailsService userDetailsService;

    private static final Logger logger = LoggerFactory.getLogger(AuthController.class);

    public AuthController(UserService userService, JwtUtil jwtUtil, AuthenticationManager authenticationManager, UserDetailsService userDetailsService) {
        this.userService = userService;
        this.jwtUtil = jwtUtil;
        this.authenticationManager = authenticationManager;
        this.userDetailsService = userDetailsService;
    }

    @PostMapping("/signup")
    public ResponseEntity<?> signup(@RequestBody SignupRequest req, HttpServletRequest request) {
        String appBase = request.getScheme() + "://" + request.getServerName() + (request.getServerPort() == 80 || request.getServerPort() == 443 ? "" : ":" + request.getServerPort());
        userService.register(req.getName(), req.getEmail(), req.getPassword(), appBase);
        return ResponseEntity.ok(Map.of("message", "Registered. Check your email for verification link."));
    }

    @GetMapping("/verify")
    public ResponseEntity<?> verify(@RequestParam String token) {
        boolean ok = userService.verifyToken(token);
        if (!ok) return ResponseEntity.badRequest().body(Map.of("message", "Token invalid or expired"));
        return ResponseEntity.ok(Map.of("message", "Verified. You can now login."));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody AuthRequest req) {
        try {
            authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(req.getEmail(), req.getPassword()));
            UserDetails userDetails = userDetailsService.loadUserByUsername(req.getEmail());
            String token = jwtUtil.generateToken(userDetails.getUsername());

            logger.info("Generated JWT for user {}: {}", userDetails.getUsername(), token);

            return ResponseEntity.ok(new AuthResponse(token, userService.getUserByEmail(req.getEmail()).getName(), userDetails.getUsername())); // Assuming username is email and name for simplicity
        } catch (AuthenticationException e) {
            return ResponseEntity.status(401).body(Map.of("message", "Invalid credentials or not verified"));
        }
    }
}
