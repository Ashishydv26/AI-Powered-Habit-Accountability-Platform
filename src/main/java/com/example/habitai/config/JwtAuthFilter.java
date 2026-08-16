package com.example.habitai.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final ObjectProvider<UserDetailsService> userDetailsServiceObjectProvider;

    private static final Logger logger = LoggerFactory.getLogger(JwtAuthFilter.class);

    public JwtAuthFilter(JwtUtil jwtUtil, ObjectProvider<UserDetailsService> userDetailsServiceObjectProvider) {
        this.jwtUtil = jwtUtil;
        this.userDetailsServiceObjectProvider = userDetailsServiceObjectProvider;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        final String authHeader = request.getHeader("Authorization");
        final String jwt;
        final String userEmail;

        logger.info("Authorization Header: {}", authHeader);

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            logger.warn("Missing or invalid Authorization header.");
            filterChain.doFilter(request, response);
            return;
        }

        jwt = authHeader.substring(7);
        logger.info("Extracted JWT: {}", jwt);

        try {
            userEmail = jwtUtil.extractUsername(jwt);
            logger.info("Extracted User Email: {}", userEmail);
        } catch (Exception e) {
            logger.error("Error extracting username from JWT: {}", e.getMessage());
            filterChain.doFilter(request, response);
            return;
        }

        if (userEmail != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            UserDetailsService userDetailsService = userDetailsServiceObjectProvider.getObject();
            UserDetails userDetails = userDetailsService.loadUserByUsername(userEmail);
            
            boolean isTokenValid = jwtUtil.validateToken(jwt, userDetails);
            logger.info("JWT Validation Result for user {}: {}", userEmail, isTokenValid);

            if (isTokenValid) {
                UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                        userDetails,
                        null,
                        userDetails.getAuthorities()
                );
                authToken.setDetails(
                        new WebAuthenticationDetailsSource().buildDetails(request)
                );
                SecurityContextHolder.getContext().setAuthentication(authToken);
                logger.info("SecurityContextHolder updated for user: {}", userEmail);
            } else {
                logger.warn("Invalid JWT for user: {}", userEmail);
            }
        } else if (userEmail == null) {
            logger.warn("User email could not be extracted from JWT.");
        } else {
            logger.info("User already authenticated in SecurityContextHolder: {}", userEmail);
        }
        filterChain.doFilter(request, response);
    }
}
