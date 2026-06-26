package com.banking.aml.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("JWT Authentication Filter Unit Tests")
class JwtAuthenticationFilterTest {

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @Mock
    private TokenBlacklistService tokenBlacklistService;

    @Mock
    private HttpServletRequest request;

    @Mock
    private HttpServletResponse response;

    @Mock
    private FilterChain filterChain;

    @Mock
    private SecurityContext securityContext;

    @InjectMocks
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    private static final String VALID_TOKEN = "eyJhbGciOiJIUzUxMiJ9.eyJzdWIiOiJVU1ItMTIzIn0.signature";
    private static final String INVALID_TOKEN = "invalid.token.here";
    private static final String USER_ID = "USR-123456789";
    private static final List<String> ROLES = Arrays.asList("ROLE_ADMIN", "ROLE_USER");

    @BeforeEach
    void setUp() {
        SecurityContextHolder.setContext(securityContext);
    }

    // ==================== SUCCESSFUL AUTHENTICATION TESTS ====================

    @Test
    @DisplayName("Should authenticate user with valid token")
    void should_AuthenticateUser_When_TokenIsValid() throws ServletException, IOException {
        // Given
        when(request.getHeader("Authorization")).thenReturn("Bearer " + VALID_TOKEN);
        when(jwtTokenProvider.validateToken(VALID_TOKEN)).thenReturn(true);
        when(tokenBlacklistService.isTokenBlacklisted(VALID_TOKEN)).thenReturn(false);
        when(jwtTokenProvider.getUserIdFromToken(VALID_TOKEN)).thenReturn(USER_ID);
        when(jwtTokenProvider.getRolesFromToken(VALID_TOKEN)).thenReturn(ROLES);

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        verify(securityContext, times(1)).setAuthentication(any(Authentication.class));
        verify(filterChain, times(1)).doFilter(request, response);
    }

    @Test
    @DisplayName("Should set correct user ID in authentication")
    void should_SetCorrectUserId_When_AuthenticationIsSet() throws ServletException, IOException {
        // Given
        when(request.getHeader("Authorization")).thenReturn("Bearer " + VALID_TOKEN);
        when(jwtTokenProvider.validateToken(VALID_TOKEN)).thenReturn(true);
        when(tokenBlacklistService.isTokenBlacklisted(VALID_TOKEN)).thenReturn(false);
        when(jwtTokenProvider.getUserIdFromToken(VALID_TOKEN)).thenReturn(USER_ID);
        when(jwtTokenProvider.getRolesFromToken(VALID_TOKEN)).thenReturn(ROLES);

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        verify(jwtTokenProvider, times(1)).getUserIdFromToken(VALID_TOKEN);
        verify(securityContext).setAuthentication(argThat(auth ->
                auth.getPrincipal().equals(USER_ID)
        ));
    }

    @Test
    @DisplayName("Should set correct authorities from roles")
    void should_SetCorrectAuthorities_When_RolesAreProvided() throws ServletException, IOException {
        // Given
        when(request.getHeader("Authorization")).thenReturn("Bearer " + VALID_TOKEN);
        when(jwtTokenProvider.validateToken(VALID_TOKEN)).thenReturn(true);
        when(tokenBlacklistService.isTokenBlacklisted(VALID_TOKEN)).thenReturn(false);
        when(jwtTokenProvider.getUserIdFromToken(VALID_TOKEN)).thenReturn(USER_ID);
        when(jwtTokenProvider.getRolesFromToken(VALID_TOKEN)).thenReturn(ROLES);

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        verify(jwtTokenProvider, times(1)).getRolesFromToken(VALID_TOKEN);
        verify(securityContext).setAuthentication(argThat(auth -> {
            List<SimpleGrantedAuthority> authorities = (List<SimpleGrantedAuthority>) auth.getAuthorities();
            return authorities.size() == 2 &&
                   authorities.stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")) &&
                   authorities.stream().anyMatch(a -> a.getAuthority().equals("ROLE_USER"));
        }));
    }

    @Test
    @DisplayName("Should handle single role correctly")
    void should_AuthenticateUser_When_UserHasSingleRole() throws ServletException, IOException {
        // Given
        List<String> singleRole = Arrays.asList("ROLE_CUSTOMER");
        when(request.getHeader("Authorization")).thenReturn("Bearer " + VALID_TOKEN);
        when(jwtTokenProvider.validateToken(VALID_TOKEN)).thenReturn(true);
        when(tokenBlacklistService.isTokenBlacklisted(VALID_TOKEN)).thenReturn(false);
        when(jwtTokenProvider.getUserIdFromToken(VALID_TOKEN)).thenReturn(USER_ID);
        when(jwtTokenProvider.getRolesFromToken(VALID_TOKEN)).thenReturn(singleRole);

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        verify(securityContext).setAuthentication(argThat(auth ->
                auth.getAuthorities().size() == 1
        ));
        verify(filterChain, times(1)).doFilter(request, response);
    }

    @Test
    @DisplayName("Should always call filter chain even after successful authentication")
    void should_CallFilterChain_When_AuthenticationSuccessful() throws ServletException, IOException {
        // Given
        when(request.getHeader("Authorization")).thenReturn("Bearer " + VALID_TOKEN);
        when(jwtTokenProvider.validateToken(VALID_TOKEN)).thenReturn(true);
        when(tokenBlacklistService.isTokenBlacklisted(VALID_TOKEN)).thenReturn(false);
        when(jwtTokenProvider.getUserIdFromToken(VALID_TOKEN)).thenReturn(USER_ID);
        when(jwtTokenProvider.getRolesFromToken(VALID_TOKEN)).thenReturn(ROLES);

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        verify(filterChain, times(1)).doFilter(request, response);
    }

    // ==================== MISSING OR INVALID TOKEN TESTS ====================

    @Test
    @DisplayName("Should not authenticate when Authorization header is missing")
    void should_NotAuthenticate_When_AuthorizationHeaderMissing() throws ServletException, IOException {
        // Given
        when(request.getHeader("Authorization")).thenReturn(null);

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        verify(securityContext, never()).setAuthentication(any());
        verify(filterChain, times(1)).doFilter(request, response);
    }

    @Test
    @DisplayName("Should not authenticate when Authorization header is empty")
    void should_NotAuthenticate_When_AuthorizationHeaderEmpty() throws ServletException, IOException {
        // Given
        when(request.getHeader("Authorization")).thenReturn("");

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        verify(securityContext, never()).setAuthentication(any());
        verify(filterChain, times(1)).doFilter(request, response);
    }

    @Test
    @DisplayName("Should not authenticate when Bearer prefix is missing")
    void should_NotAuthenticate_When_BearerPrefixMissing() throws ServletException, IOException {
        // Given
        when(request.getHeader("Authorization")).thenReturn(VALID_TOKEN); // No "Bearer " prefix

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        verify(securityContext, never()).setAuthentication(any());
        verify(filterChain, times(1)).doFilter(request, response);
    }

    @Test
    @DisplayName("Should not authenticate when token validation fails")
    void should_NotAuthenticate_When_TokenValidationFails() throws ServletException, IOException {
        // Given
        when(request.getHeader("Authorization")).thenReturn("Bearer " + INVALID_TOKEN);
        when(jwtTokenProvider.validateToken(INVALID_TOKEN)).thenReturn(false);

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        verify(jwtTokenProvider, times(1)).validateToken(INVALID_TOKEN);
        verify(securityContext, never()).setAuthentication(any());
        verify(filterChain, times(1)).doFilter(request, response);
    }

    @Test
    @DisplayName("Should extract token after Bearer prefix")
    void should_ExtractToken_When_BearerPrefixPresent() throws ServletException, IOException {
        // Given
        when(request.getHeader("Authorization")).thenReturn("Bearer " + VALID_TOKEN);
        when(jwtTokenProvider.validateToken(VALID_TOKEN)).thenReturn(false);

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        verify(jwtTokenProvider, times(1)).validateToken(VALID_TOKEN); // Should extract token after "Bearer "
    }

    @Test
    @DisplayName("Should handle token with extra spaces in Bearer prefix")
    void should_NotAuthenticate_When_BearerHasExtraSpaces() throws ServletException, IOException {
        // Given
        when(request.getHeader("Authorization")).thenReturn("Bearer  " + VALID_TOKEN); // Two spaces

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        verify(securityContext, never()).setAuthentication(any());
        verify(filterChain, times(1)).doFilter(request, response);
    }

    // ==================== BLACKLISTED TOKEN TESTS ====================

    @Test
    @DisplayName("Should reject blacklisted token")
    void should_RejectToken_When_TokenIsBlacklisted() throws ServletException, IOException {
        // Given
        when(request.getHeader("Authorization")).thenReturn("Bearer " + VALID_TOKEN);
        when(jwtTokenProvider.validateToken(VALID_TOKEN)).thenReturn(true);
        when(tokenBlacklistService.isTokenBlacklisted(VALID_TOKEN)).thenReturn(true);

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        verify(tokenBlacklistService, times(1)).isTokenBlacklisted(VALID_TOKEN);
        verify(response, times(1)).setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        verify(securityContext, never()).setAuthentication(any());
        verify(filterChain, never()).doFilter(request, response); // Filter chain should NOT be called
    }

    @Test
    @DisplayName("Should set 401 status when token is blacklisted")
    void should_Return401_When_TokenIsBlacklisted() throws ServletException, IOException {
        // Given
        when(request.getHeader("Authorization")).thenReturn("Bearer " + VALID_TOKEN);
        when(jwtTokenProvider.validateToken(VALID_TOKEN)).thenReturn(true);
        when(tokenBlacklistService.isTokenBlacklisted(VALID_TOKEN)).thenReturn(true);

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        verify(response, times(1)).setStatus(401);
    }

    @Test
    @DisplayName("Should not call filter chain when token is blacklisted")
    void should_NotCallFilterChain_When_TokenIsBlacklisted() throws ServletException, IOException {
        // Given
        when(request.getHeader("Authorization")).thenReturn("Bearer " + VALID_TOKEN);
        when(jwtTokenProvider.validateToken(VALID_TOKEN)).thenReturn(true);
        when(tokenBlacklistService.isTokenBlacklisted(VALID_TOKEN)).thenReturn(true);

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        verify(filterChain, never()).doFilter(any(), any());
    }

    // ==================== EXCEPTION HANDLING TESTS ====================

    @Test
    @DisplayName("Should handle exception gracefully and continue filter chain")
    void should_ContinueFilterChain_When_ExceptionOccurs() throws ServletException, IOException {
        // Given
        when(request.getHeader("Authorization")).thenReturn("Bearer " + VALID_TOKEN);
        when(jwtTokenProvider.validateToken(VALID_TOKEN)).thenThrow(new RuntimeException("Token validation error"));

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        verify(securityContext, never()).setAuthentication(any());
        verify(filterChain, times(1)).doFilter(request, response); // Should still call filter chain
    }

    @Test
    @DisplayName("Should handle exception during user ID extraction")
    void should_HandleException_When_UserIdExtractionFails() throws ServletException, IOException {
        // Given
        when(request.getHeader("Authorization")).thenReturn("Bearer " + VALID_TOKEN);
        when(jwtTokenProvider.validateToken(VALID_TOKEN)).thenReturn(true);
        when(tokenBlacklistService.isTokenBlacklisted(VALID_TOKEN)).thenReturn(false);
        when(jwtTokenProvider.getUserIdFromToken(VALID_TOKEN)).thenThrow(new RuntimeException("Cannot extract user ID"));

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        verify(securityContext, never()).setAuthentication(any());
        verify(filterChain, times(1)).doFilter(request, response);
    }

    @Test
    @DisplayName("Should handle exception during roles extraction")
    void should_HandleException_When_RolesExtractionFails() throws ServletException, IOException {
        // Given
        when(request.getHeader("Authorization")).thenReturn("Bearer " + VALID_TOKEN);
        when(jwtTokenProvider.validateToken(VALID_TOKEN)).thenReturn(true);
        when(tokenBlacklistService.isTokenBlacklisted(VALID_TOKEN)).thenReturn(false);
        when(jwtTokenProvider.getUserIdFromToken(VALID_TOKEN)).thenReturn(USER_ID);
        when(jwtTokenProvider.getRolesFromToken(VALID_TOKEN)).thenThrow(new RuntimeException("Cannot extract roles"));

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        verify(securityContext, never()).setAuthentication(any());
        verify(filterChain, times(1)).doFilter(request, response);
    }

    @Test
    @DisplayName("Should handle exception from blacklist service")
    void should_HandleException_When_BlacklistServiceFails() throws ServletException, IOException {
        // Given
        when(request.getHeader("Authorization")).thenReturn("Bearer " + VALID_TOKEN);
        when(jwtTokenProvider.validateToken(VALID_TOKEN)).thenReturn(true);
        when(tokenBlacklistService.isTokenBlacklisted(VALID_TOKEN)).thenThrow(new RuntimeException("Redis connection failed"));

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        verify(securityContext, never()).setAuthentication(any());
        verify(filterChain, times(1)).doFilter(request, response);
    }

    // ==================== EDGE CASES ====================

    @Test
    @DisplayName("Should handle Authorization header with lowercase bearer")
    void should_NotAuthenticate_When_BearerIsLowercase() throws ServletException, IOException {
        // Given
        when(request.getHeader("Authorization")).thenReturn("bearer " + VALID_TOKEN); // lowercase

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        verify(securityContext, never()).setAuthentication(any());
        verify(filterChain, times(1)).doFilter(request, response);
    }

    @Test
    @DisplayName("Should handle very long token")
    void should_AuthenticateUser_When_TokenIsVeryLong() throws ServletException, IOException {
        // Given
        String longToken = "a".repeat(1000);
        when(request.getHeader("Authorization")).thenReturn("Bearer " + longToken);
        when(jwtTokenProvider.validateToken(longToken)).thenReturn(true);
        when(tokenBlacklistService.isTokenBlacklisted(longToken)).thenReturn(false);
        when(jwtTokenProvider.getUserIdFromToken(longToken)).thenReturn(USER_ID);
        when(jwtTokenProvider.getRolesFromToken(longToken)).thenReturn(ROLES);

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        verify(securityContext, times(1)).setAuthentication(any());
        verify(filterChain, times(1)).doFilter(request, response);
    }

    @Test
    @DisplayName("Should handle empty roles list")
    void should_AuthenticateUser_When_RolesListIsEmpty() throws ServletException, IOException {
        // Given
        List<String> emptyRoles = Arrays.asList();
        when(request.getHeader("Authorization")).thenReturn("Bearer " + VALID_TOKEN);
        when(jwtTokenProvider.validateToken(VALID_TOKEN)).thenReturn(true);
        when(tokenBlacklistService.isTokenBlacklisted(VALID_TOKEN)).thenReturn(false);
        when(jwtTokenProvider.getUserIdFromToken(VALID_TOKEN)).thenReturn(USER_ID);
        when(jwtTokenProvider.getRolesFromToken(VALID_TOKEN)).thenReturn(emptyRoles);

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        verify(securityContext).setAuthentication(argThat(auth ->
                auth.getAuthorities().isEmpty()
        ));
        verify(filterChain, times(1)).doFilter(request, response);
    }

    @Test
    @DisplayName("Should handle multiple roles")
    void should_AuthenticateUser_When_UserHasMultipleRoles() throws ServletException, IOException {
        // Given
        List<String> multipleRoles = Arrays.asList("ROLE_ADMIN", "ROLE_MANAGER", "ROLE_USER", "ROLE_AUDITOR");
        when(request.getHeader("Authorization")).thenReturn("Bearer " + VALID_TOKEN);
        when(jwtTokenProvider.validateToken(VALID_TOKEN)).thenReturn(true);
        when(tokenBlacklistService.isTokenBlacklisted(VALID_TOKEN)).thenReturn(false);
        when(jwtTokenProvider.getUserIdFromToken(VALID_TOKEN)).thenReturn(USER_ID);
        when(jwtTokenProvider.getRolesFromToken(VALID_TOKEN)).thenReturn(multipleRoles);

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        verify(securityContext).setAuthentication(argThat(auth ->
                auth.getAuthorities().size() == 4
        ));
        verify(filterChain, times(1)).doFilter(request, response);
    }

    @Test
    @DisplayName("Should not authenticate when token is just Bearer")
    void should_NotAuthenticate_When_TokenIsJustBearer() throws ServletException, IOException {
        // Given
        when(request.getHeader("Authorization")).thenReturn("Bearer ");

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        verify(securityContext, never()).setAuthentication(any());
        verify(filterChain, times(1)).doFilter(request, response);
    }

    @Test
    @DisplayName("Should not authenticate when Authorization has wrong format")
    void should_NotAuthenticate_When_AuthorizationFormatIsWrong() throws ServletException, IOException {
        // Given
        when(request.getHeader("Authorization")).thenReturn("Basic " + VALID_TOKEN); // Wrong auth type

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        verify(securityContext, never()).setAuthentication(any());
        verify(filterChain, times(1)).doFilter(request, response);
    }
}
