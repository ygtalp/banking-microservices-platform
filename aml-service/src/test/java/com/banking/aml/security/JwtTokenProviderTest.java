package com.banking.aml.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

@DisplayName("JwtTokenProvider Unit Tests")
class JwtTokenProviderTest {

    private JwtTokenProvider jwtTokenProvider;
    private SecretKey secretKey;
    private static final String TEST_SECRET = "TestSecretKeyForJWTTokenGenerationInTestEnvironmentMustBeLongEnough256Bits";
    private static final String TEST_USER_ID = "USR-123456789";
    private static final List<String> TEST_ROLES = Arrays.asList("ROLE_ADMIN", "ROLE_USER");

    @BeforeEach
    void setUp() {
        jwtTokenProvider = new JwtTokenProvider(TEST_SECRET);
        secretKey = Keys.hmacShaKeyFor(TEST_SECRET.getBytes(StandardCharsets.UTF_8));
    }

    // ==================== TOKEN VALIDATION TESTS ====================

    @Test
    @DisplayName("Should validate a valid token successfully")
    void should_ValidateToken_When_TokenIsValid() {
        // Given
        String validToken = createValidToken(TEST_USER_ID, TEST_ROLES, 900000L); // 15 minutes

        // When
        boolean isValid = jwtTokenProvider.validateToken(validToken);

        // Then
        assertTrue(isValid, "Valid token should be accepted");
    }

    @Test
    @DisplayName("Should reject expired token")
    void should_RejectToken_When_TokenIsExpired() {
        // Given
        String expiredToken = createValidToken(TEST_USER_ID, TEST_ROLES, -1000L); // Expired 1 second ago

        // When
        boolean isValid = jwtTokenProvider.validateToken(expiredToken);

        // Then
        assertFalse(isValid, "Expired token should be rejected");
    }

    @Test
    @DisplayName("Should reject malformed token")
    void should_RejectToken_When_TokenIsMalformed() {
        // Given
        String malformedToken = "this.is.not.a.valid.token";

        // When
        boolean isValid = jwtTokenProvider.validateToken(malformedToken);

        // Then
        assertFalse(isValid, "Malformed token should be rejected");
    }

    @Test
    @DisplayName("Should reject token with invalid signature")
    void should_RejectToken_When_SignatureIsInvalid() {
        // Given
        String wrongSecret = "WrongSecretKeyThatWillCauseSignatureValidationFailureForTestingPurpose";
        SecretKey wrongKey = Keys.hmacShaKeyFor(wrongSecret.getBytes(StandardCharsets.UTF_8));

        String invalidToken = Jwts.builder()
                .setSubject(TEST_USER_ID)
                .claim("roles", TEST_ROLES)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + 900000))
                .signWith(wrongKey, SignatureAlgorithm.HS512)
                .compact();

        // When
        boolean isValid = jwtTokenProvider.validateToken(invalidToken);

        // Then
        assertFalse(isValid, "Token with invalid signature should be rejected");
    }

    @Test
    @DisplayName("Should reject empty token")
    void should_RejectToken_When_TokenIsEmpty() {
        // When
        boolean isValid = jwtTokenProvider.validateToken("");

        // Then
        assertFalse(isValid, "Empty token should be rejected");
    }

    @Test
    @DisplayName("Should reject null token")
    void should_RejectToken_When_TokenIsNull() {
        // When
        boolean isValid = jwtTokenProvider.validateToken(null);

        // Then
        assertFalse(isValid, "Null token should be rejected");
    }

    @Test
    @DisplayName("Should reject token with only one part")
    void should_RejectToken_When_TokenHasOnePart() {
        // Given
        String singlePartToken = "just-one-part";

        // When
        boolean isValid = jwtTokenProvider.validateToken(singlePartToken);

        // Then
        assertFalse(isValid, "Single-part token should be rejected");
    }

    @Test
    @DisplayName("Should reject token with only two parts")
    void should_RejectToken_When_TokenHasTwoParts() {
        // Given
        String twoPartToken = "header.payload";

        // When
        boolean isValid = jwtTokenProvider.validateToken(twoPartToken);

        // Then
        assertFalse(isValid, "Two-part token should be rejected");
    }

    @Test
    @DisplayName("Should reject token with whitespace")
    void should_RejectToken_When_TokenHasWhitespace() {
        // Given
        String tokenWithSpaces = "header.payload.signature with spaces";

        // When
        boolean isValid = jwtTokenProvider.validateToken(tokenWithSpaces);

        // Then
        assertFalse(isValid, "Token with whitespace should be rejected");
    }

    // ==================== USER ID EXTRACTION TESTS ====================

    @Test
    @DisplayName("Should extract user ID from valid token")
    void should_ExtractUserId_When_TokenIsValid() {
        // Given
        String validToken = createValidToken(TEST_USER_ID, TEST_ROLES, 900000L);

        // When
        String extractedUserId = jwtTokenProvider.getUserIdFromToken(validToken);

        // Then
        assertNotNull(extractedUserId);
        assertEquals(TEST_USER_ID, extractedUserId, "Extracted user ID should match the original");
    }

    @Test
    @DisplayName("Should extract different user IDs from different tokens")
    void should_ExtractDifferentUserIds_When_TokensAreDifferent() {
        // Given
        String userId1 = "USR-111111111";
        String userId2 = "USR-222222222";
        String token1 = createValidToken(userId1, TEST_ROLES, 900000L);
        String token2 = createValidToken(userId2, TEST_ROLES, 900000L);

        // When
        String extractedUserId1 = jwtTokenProvider.getUserIdFromToken(token1);
        String extractedUserId2 = jwtTokenProvider.getUserIdFromToken(token2);

        // Then
        assertEquals(userId1, extractedUserId1);
        assertEquals(userId2, extractedUserId2);
        assertNotEquals(extractedUserId1, extractedUserId2);
    }

    @Test
    @DisplayName("Should handle long user IDs")
    void should_ExtractUserId_When_UserIdIsLong() {
        // Given
        String longUserId = "USR-" + "A".repeat(100);
        String validToken = createValidToken(longUserId, TEST_ROLES, 900000L);

        // When
        String extractedUserId = jwtTokenProvider.getUserIdFromToken(validToken);

        // Then
        assertEquals(longUserId, extractedUserId);
    }

    @Test
    @DisplayName("Should handle user ID with special characters")
    void should_ExtractUserId_When_UserIdHasSpecialCharacters() {
        // Given
        String specialUserId = "USR-123@test.com";
        String validToken = createValidToken(specialUserId, TEST_ROLES, 900000L);

        // When
        String extractedUserId = jwtTokenProvider.getUserIdFromToken(validToken);

        // Then
        assertEquals(specialUserId, extractedUserId);
    }

    // ==================== ROLES EXTRACTION TESTS ====================

    @Test
    @DisplayName("Should extract roles from valid token")
    void should_ExtractRoles_When_TokenIsValid() {
        // Given
        String validToken = createValidToken(TEST_USER_ID, TEST_ROLES, 900000L);

        // When
        List<String> extractedRoles = jwtTokenProvider.getRolesFromToken(validToken);

        // Then
        assertNotNull(extractedRoles);
        assertEquals(2, extractedRoles.size());
        assertThat(extractedRoles).containsExactlyInAnyOrderElementsOf(TEST_ROLES);
    }

    @Test
    @DisplayName("Should extract single role")
    void should_ExtractRoles_When_TokenHasSingleRole() {
        // Given
        List<String> singleRole = Arrays.asList("ROLE_CUSTOMER");
        String validToken = createValidToken(TEST_USER_ID, singleRole, 900000L);

        // When
        List<String> extractedRoles = jwtTokenProvider.getRolesFromToken(validToken);

        // Then
        assertNotNull(extractedRoles);
        assertEquals(1, extractedRoles.size());
        assertEquals("ROLE_CUSTOMER", extractedRoles.get(0));
    }

    @Test
    @DisplayName("Should extract multiple roles")
    void should_ExtractRoles_When_TokenHasMultipleRoles() {
        // Given
        List<String> multipleRoles = Arrays.asList("ROLE_ADMIN", "ROLE_MANAGER", "ROLE_USER", "ROLE_AUDITOR");
        String validToken = createValidToken(TEST_USER_ID, multipleRoles, 900000L);

        // When
        List<String> extractedRoles = jwtTokenProvider.getRolesFromToken(validToken);

        // Then
        assertNotNull(extractedRoles);
        assertEquals(4, extractedRoles.size());
        assertThat(extractedRoles).containsExactlyInAnyOrderElementsOf(multipleRoles);
    }

    @Test
    @DisplayName("Should handle token with empty roles list")
    void should_ExtractEmptyRoles_When_TokenHasNoRoles() {
        // Given
        List<String> emptyRoles = Arrays.asList();
        String validToken = createValidToken(TEST_USER_ID, emptyRoles, 900000L);

        // When
        List<String> extractedRoles = jwtTokenProvider.getRolesFromToken(validToken);

        // Then
        assertNotNull(extractedRoles);
        assertTrue(extractedRoles.isEmpty());
    }

    // ==================== INTEGRATION TESTS ====================

    @Test
    @DisplayName("Should validate and extract user ID from same token")
    void should_ValidateAndExtractUserId_When_TokenIsValid() {
        // Given
        String validToken = createValidToken(TEST_USER_ID, TEST_ROLES, 900000L);

        // When
        boolean isValid = jwtTokenProvider.validateToken(validToken);
        String extractedUserId = jwtTokenProvider.getUserIdFromToken(validToken);

        // Then
        assertTrue(isValid);
        assertEquals(TEST_USER_ID, extractedUserId);
    }

    @Test
    @DisplayName("Should validate and extract roles from same token")
    void should_ValidateAndExtractRoles_When_TokenIsValid() {
        // Given
        String validToken = createValidToken(TEST_USER_ID, TEST_ROLES, 900000L);

        // When
        boolean isValid = jwtTokenProvider.validateToken(validToken);
        List<String> extractedRoles = jwtTokenProvider.getRolesFromToken(validToken);

        // Then
        assertTrue(isValid);
        assertThat(extractedRoles).containsExactlyInAnyOrderElementsOf(TEST_ROLES);
    }

    @Test
    @DisplayName("Should validate and extract all data from same token")
    void should_ValidateAndExtractAllData_When_TokenIsValid() {
        // Given
        String userId = "USR-987654321";
        List<String> roles = Arrays.asList("ROLE_ANALYST", "ROLE_VIEWER");
        String validToken = createValidToken(userId, roles, 900000L);

        // When
        boolean isValid = jwtTokenProvider.validateToken(validToken);
        String extractedUserId = jwtTokenProvider.getUserIdFromToken(validToken);
        List<String> extractedRoles = jwtTokenProvider.getRolesFromToken(validToken);

        // Then
        assertTrue(isValid, "Token should be valid");
        assertEquals(userId, extractedUserId, "User ID should match");
        assertThat(extractedRoles).containsExactlyInAnyOrderElementsOf(roles);
    }

    @Test
    @DisplayName("Should handle token expiring soon")
    void should_ValidateToken_When_ExpiringIn1Second() {
        // Given - Token expiring in 1 second
        String token = createValidToken(TEST_USER_ID, TEST_ROLES, 1000L);

        // When
        boolean isValid = jwtTokenProvider.validateToken(token);

        // Then
        assertTrue(isValid, "Token should still be valid before expiration");
    }

    @Test
    @DisplayName("Should process token with long expiration time")
    void should_ValidateToken_When_ExpirationIsVeryLong() {
        // Given - Token expiring in 7 days
        String token = createValidToken(TEST_USER_ID, TEST_ROLES, 604800000L);

        // When
        boolean isValid = jwtTokenProvider.validateToken(token);

        // Then
        assertTrue(isValid, "Token with long expiration should be valid");
    }

    // ==================== HELPER METHODS ====================

    /**
     * Helper method to create a valid JWT token for testing
     */
    private String createValidToken(String userId, List<String> roles, long expirationMillis) {
        Date now = new Date();
        Date expirationDate = new Date(now.getTime() + expirationMillis);

        return Jwts.builder()
                .setSubject(userId)
                .claim("roles", roles)
                .setIssuedAt(now)
                .setExpiration(expirationDate)
                .signWith(secretKey, SignatureAlgorithm.HS512)
                .compact();
    }
}
