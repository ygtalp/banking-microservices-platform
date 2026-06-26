package com.banking.aml.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Token Blacklist Service Unit Tests")
class TokenBlacklistServiceTest {

    @Mock
    private RedisTemplate<String, String> redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @InjectMocks
    private TokenBlacklistService tokenBlacklistService;

    private String validToken;
    private static final long VALID_EXPIRATION_MS = 900000L; // 15 minutes
    private static final long SHORT_EXPIRATION_MS = 1000L; // 1 second
    private static final long LONG_EXPIRATION_MS = 86400000L; // 24 hours

    @BeforeEach
    void setUp() {
        validToken = "eyJhbGciOiJIUzUxMiJ9.eyJzdWIiOiJVU1ItMTIzNDU2Nzg5In0.signature";
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    // ==================== BLACKLIST TOKEN TESTS ====================

    @Test
    @DisplayName("Should blacklist token with correct TTL")
    void should_BlacklistToken_When_ValidTokenAndTTLProvided() {
        // When
        tokenBlacklistService.blacklistToken(validToken, VALID_EXPIRATION_MS);

        // Then
        verify(valueOperations, times(1)).set(
                eq("blacklist:" + validToken),
                eq("blacklisted"),
                eq(VALID_EXPIRATION_MS),
                eq(TimeUnit.MILLISECONDS)
        );
    }

    @Test
    @DisplayName("Should blacklist token with short TTL")
    void should_BlacklistToken_When_TTLIsShort() {
        // When
        tokenBlacklistService.blacklistToken(validToken, SHORT_EXPIRATION_MS);

        // Then
        verify(valueOperations, times(1)).set(
                eq("blacklist:" + validToken),
                eq("blacklisted"),
                eq(SHORT_EXPIRATION_MS),
                eq(TimeUnit.MILLISECONDS)
        );
    }

    @Test
    @DisplayName("Should blacklist token with long TTL")
    void should_BlacklistToken_When_TTLIsLong() {
        // When
        tokenBlacklistService.blacklistToken(validToken, LONG_EXPIRATION_MS);

        // Then
        verify(valueOperations, times(1)).set(
                eq("blacklist:" + validToken),
                eq("blacklisted"),
                eq(LONG_EXPIRATION_MS),
                eq(TimeUnit.MILLISECONDS)
        );
    }

    @Test
    @DisplayName("Should blacklist token with zero TTL")
    void should_BlacklistToken_When_TTLIsZero() {
        // When
        tokenBlacklistService.blacklistToken(validToken, 0L);

        // Then
        verify(valueOperations, times(1)).set(
                eq("blacklist:" + validToken),
                eq("blacklisted"),
                eq(0L),
                eq(TimeUnit.MILLISECONDS)
        );
    }

    @Test
    @DisplayName("Should blacklist token with negative TTL")
    void should_BlacklistToken_When_TTLIsNegative() {
        // When
        tokenBlacklistService.blacklistToken(validToken, -1000L);

        // Then
        verify(valueOperations, times(1)).set(
                eq("blacklist:" + validToken),
                eq("blacklisted"),
                eq(-1000L),
                eq(TimeUnit.MILLISECONDS)
        );
    }

    @Test
    @DisplayName("Should blacklist short token")
    void should_BlacklistToken_When_TokenIsShort() {
        // Given
        String shortToken = "short.token.abc";

        // When
        tokenBlacklistService.blacklistToken(shortToken, VALID_EXPIRATION_MS);

        // Then
        verify(valueOperations, times(1)).set(
                eq("blacklist:" + shortToken),
                eq("blacklisted"),
                eq(VALID_EXPIRATION_MS),
                eq(TimeUnit.MILLISECONDS)
        );
    }

    @Test
    @DisplayName("Should blacklist long token")
    void should_BlacklistToken_When_TokenIsLong() {
        // Given
        String longToken = "eyJhbGciOiJIUzUxMiJ9.eyJzdWIiOiJ1c2VyQGV4YW1wbGUuY29tIiwiaWF0IjoxNzA0MDY3MjAwLCJleHAiOjE3MDQwNzA4MDB9.VGhpcyBpcyBhIHZlcnkgbG9uZyB0b2tlbiB3aXRoIG1hbnkgY2hhcmFjdGVycyB0byB0ZXN0IGhhbmRsaW5n";

        // When
        tokenBlacklistService.blacklistToken(longToken, VALID_EXPIRATION_MS);

        // Then
        verify(valueOperations, times(1)).set(
                eq("blacklist:" + longToken),
                eq("blacklisted"),
                eq(VALID_EXPIRATION_MS),
                eq(TimeUnit.MILLISECONDS)
        );
    }

    @Test
    @DisplayName("Should blacklist multiple different tokens")
    void should_BlacklistTokens_When_MultipleDifferentTokensProvided() {
        // Given
        String token1 = "token1.header.payload";
        String token2 = "token2.header.payload";
        String token3 = "token3.header.payload";

        // When
        tokenBlacklistService.blacklistToken(token1, VALID_EXPIRATION_MS);
        tokenBlacklistService.blacklistToken(token2, VALID_EXPIRATION_MS);
        tokenBlacklistService.blacklistToken(token3, VALID_EXPIRATION_MS);

        // Then
        verify(valueOperations, times(1)).set(eq("blacklist:" + token1), eq("blacklisted"), anyLong(), eq(TimeUnit.MILLISECONDS));
        verify(valueOperations, times(1)).set(eq("blacklist:" + token2), eq("blacklisted"), anyLong(), eq(TimeUnit.MILLISECONDS));
        verify(valueOperations, times(1)).set(eq("blacklist:" + token3), eq("blacklisted"), anyLong(), eq(TimeUnit.MILLISECONDS));
    }

    @Test
    @DisplayName("Should overwrite existing blacklisted token")
    void should_OverwriteBlacklistedToken_When_SameTokenBlacklistedTwice() {
        // When
        tokenBlacklistService.blacklistToken(validToken, VALID_EXPIRATION_MS);
        tokenBlacklistService.blacklistToken(validToken, LONG_EXPIRATION_MS); // Second blacklist with different TTL

        // Then
        verify(valueOperations, times(2)).set(
                eq("blacklist:" + validToken),
                eq("blacklisted"),
                anyLong(),
                eq(TimeUnit.MILLISECONDS)
        );
    }

    @Test
    @DisplayName("Should use correct Redis key prefix for blacklist")
    void should_UseCorrectKeyPrefix_When_BlacklistingToken() {
        // When
        tokenBlacklistService.blacklistToken(validToken, VALID_EXPIRATION_MS);

        // Then
        verify(valueOperations, times(1)).set(
                startsWith("blacklist:"),
                anyString(),
                anyLong(),
                eq(TimeUnit.MILLISECONDS)
        );
    }

    // ==================== CHECK BLACKLIST STATUS TESTS ====================

    @Test
    @DisplayName("Should return true when token is blacklisted")
    void should_ReturnTrue_When_TokenIsBlacklisted() {
        // Given
        when(redisTemplate.hasKey("blacklist:" + validToken)).thenReturn(true);

        // When
        boolean isBlacklisted = tokenBlacklistService.isTokenBlacklisted(validToken);

        // Then
        assertThat(isBlacklisted).isTrue();
        verify(redisTemplate, times(1)).hasKey("blacklist:" + validToken);
    }

    @Test
    @DisplayName("Should return false when token is not blacklisted")
    void should_ReturnFalse_When_TokenIsNotBlacklisted() {
        // Given
        when(redisTemplate.hasKey("blacklist:" + validToken)).thenReturn(false);

        // When
        boolean isBlacklisted = tokenBlacklistService.isTokenBlacklisted(validToken);

        // Then
        assertThat(isBlacklisted).isFalse();
        verify(redisTemplate, times(1)).hasKey("blacklist:" + validToken);
    }

    @Test
    @DisplayName("Should return false when Redis returns null")
    void should_ReturnFalse_When_RedisReturnsNull() {
        // Given
        when(redisTemplate.hasKey("blacklist:" + validToken)).thenReturn(null);

        // When
        boolean isBlacklisted = tokenBlacklistService.isTokenBlacklisted(validToken);

        // Then
        assertThat(isBlacklisted).isFalse();
        verify(redisTemplate, times(1)).hasKey("blacklist:" + validToken);
    }

    @Test
    @DisplayName("Should check blacklist for short token")
    void should_CheckBlacklist_When_TokenIsShort() {
        // Given
        String shortToken = "short.token";
        when(redisTemplate.hasKey("blacklist:" + shortToken)).thenReturn(true);

        // When
        boolean isBlacklisted = tokenBlacklistService.isTokenBlacklisted(shortToken);

        // Then
        assertThat(isBlacklisted).isTrue();
        verify(redisTemplate, times(1)).hasKey("blacklist:" + shortToken);
    }

    @Test
    @DisplayName("Should check blacklist for long token")
    void should_CheckBlacklist_When_TokenIsLong() {
        // Given
        String longToken = "a".repeat(500);
        when(redisTemplate.hasKey("blacklist:" + longToken)).thenReturn(false);

        // When
        boolean isBlacklisted = tokenBlacklistService.isTokenBlacklisted(longToken);

        // Then
        assertThat(isBlacklisted).isFalse();
        verify(redisTemplate, times(1)).hasKey("blacklist:" + longToken);
    }

    @Test
    @DisplayName("Should use correct Redis key prefix for checking")
    void should_UseCorrectKeyPrefix_When_CheckingBlacklist() {
        // Given
        when(redisTemplate.hasKey(anyString())).thenReturn(true);

        // When
        tokenBlacklistService.isTokenBlacklisted(validToken);

        // Then
        verify(redisTemplate, times(1)).hasKey(startsWith("blacklist:"));
    }

    // ==================== INTEGRATION TESTS ====================

    @Test
    @DisplayName("Should blacklist and then verify token is blacklisted")
    void should_VerifyTokenIsBlacklisted_When_TokenWasJustBlacklisted() {
        // Given
        when(redisTemplate.hasKey("blacklist:" + validToken)).thenReturn(true);

        // When
        tokenBlacklistService.blacklistToken(validToken, VALID_EXPIRATION_MS);
        boolean isBlacklisted = tokenBlacklistService.isTokenBlacklisted(validToken);

        // Then
        assertThat(isBlacklisted).isTrue();
        verify(valueOperations, times(1)).set(anyString(), anyString(), anyLong(), eq(TimeUnit.MILLISECONDS));
        verify(redisTemplate, times(1)).hasKey("blacklist:" + validToken);
    }

    @Test
    @DisplayName("Should handle sequential blacklist operations")
    void should_HandleSequentialOperations_When_MultipleBlacklistsAndChecks() {
        // Given
        String token1 = "token1";
        String token2 = "token2";
        when(redisTemplate.hasKey("blacklist:" + token1)).thenReturn(true);
        when(redisTemplate.hasKey("blacklist:" + token2)).thenReturn(true);

        // When
        tokenBlacklistService.blacklistToken(token1, VALID_EXPIRATION_MS);
        boolean isToken1Blacklisted = tokenBlacklistService.isTokenBlacklisted(token1);
        tokenBlacklistService.blacklistToken(token2, VALID_EXPIRATION_MS);
        boolean isToken2Blacklisted = tokenBlacklistService.isTokenBlacklisted(token2);

        // Then
        assertThat(isToken1Blacklisted).isTrue();
        assertThat(isToken2Blacklisted).isTrue();
        verify(valueOperations, times(2)).set(anyString(), anyString(), anyLong(), eq(TimeUnit.MILLISECONDS));
        verify(redisTemplate, times(2)).hasKey(anyString());
    }

    @Test
    @DisplayName("Should verify token not blacklisted before blacklisting")
    void should_VerifyTokenNotBlacklisted_When_BeforeBlacklisting() {
        // Given
        when(redisTemplate.hasKey("blacklist:" + validToken))
                .thenReturn(false) // First check: not blacklisted
                .thenReturn(true); // Second check: blacklisted

        // When
        boolean notBlacklistedBefore = tokenBlacklistService.isTokenBlacklisted(validToken);
        tokenBlacklistService.blacklistToken(validToken, VALID_EXPIRATION_MS);
        boolean blacklistedAfter = tokenBlacklistService.isTokenBlacklisted(validToken);

        // Then
        assertThat(notBlacklistedBefore).isFalse();
        assertThat(blacklistedAfter).isTrue();
    }

    // ==================== EDGE CASES ====================

    @Test
    @DisplayName("Should handle empty token string")
    void should_HandleEmptyToken_When_TokenIsEmpty() {
        // Given
        String emptyToken = "";
        when(redisTemplate.hasKey("blacklist:")).thenReturn(false);

        // When
        tokenBlacklistService.blacklistToken(emptyToken, VALID_EXPIRATION_MS);
        boolean isBlacklisted = tokenBlacklistService.isTokenBlacklisted(emptyToken);

        // Then
        assertThat(isBlacklisted).isFalse();
        verify(valueOperations, times(1)).set("blacklist:", "blacklisted", VALID_EXPIRATION_MS, TimeUnit.MILLISECONDS);
        verify(redisTemplate, times(1)).hasKey("blacklist:");
    }

    @Test
    @DisplayName("Should handle token with special characters")
    void should_HandleTokenWithSpecialCharacters_When_TokenHasSpecialChars() {
        // Given
        String specialToken = "token!@#$%^&*()_+-=[]{}|;':\",./<>?";
        when(redisTemplate.hasKey("blacklist:" + specialToken)).thenReturn(true);

        // When
        tokenBlacklistService.blacklistToken(specialToken, VALID_EXPIRATION_MS);
        boolean isBlacklisted = tokenBlacklistService.isTokenBlacklisted(specialToken);

        // Then
        assertThat(isBlacklisted).isTrue();
    }

    @Test
    @DisplayName("Should handle token with whitespace")
    void should_HandleTokenWithWhitespace_When_TokenHasSpaces() {
        // Given
        String tokenWithSpaces = "token with spaces in it";
        when(redisTemplate.hasKey("blacklist:" + tokenWithSpaces)).thenReturn(true);

        // When
        tokenBlacklistService.blacklistToken(tokenWithSpaces, VALID_EXPIRATION_MS);
        boolean isBlacklisted = tokenBlacklistService.isTokenBlacklisted(tokenWithSpaces);

        // Then
        assertThat(isBlacklisted).isTrue();
    }

    @Test
    @DisplayName("Should handle token with unicode characters")
    void should_HandleTokenWithUnicode_When_TokenHasUnicodeChars() {
        // Given
        String unicodeToken = "token测试テスト한국어";
        when(redisTemplate.hasKey("blacklist:" + unicodeToken)).thenReturn(true);

        // When
        tokenBlacklistService.blacklistToken(unicodeToken, VALID_EXPIRATION_MS);
        boolean isBlacklisted = tokenBlacklistService.isTokenBlacklisted(unicodeToken);

        // Then
        assertThat(isBlacklisted).isTrue();
    }

    @Test
    @DisplayName("Should handle very large TTL value")
    void should_HandleLargeTTL_When_TTLIsMaxLong() {
        // Given
        long veryLargeTTL = Long.MAX_VALUE;

        // When
        tokenBlacklistService.blacklistToken(validToken, veryLargeTTL);

        // Then
        verify(valueOperations, times(1)).set(
                eq("blacklist:" + validToken),
                eq("blacklisted"),
                eq(veryLargeTTL),
                eq(TimeUnit.MILLISECONDS)
        );
    }

    @Test
    @DisplayName("Should use Boolean.TRUE.equals for null-safe checking")
    void should_HandleNullSafely_When_RedisReturnsNull() {
        // Given
        when(redisTemplate.hasKey("blacklist:" + validToken)).thenReturn(null);

        // When
        boolean isBlacklisted = tokenBlacklistService.isTokenBlacklisted(validToken);

        // Then
        // Should not throw NullPointerException
        assertThat(isBlacklisted).isFalse();
    }
}
