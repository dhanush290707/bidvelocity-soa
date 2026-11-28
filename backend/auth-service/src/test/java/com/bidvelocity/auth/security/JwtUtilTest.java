package com.bidvelocity.auth.security;

import com.bidvelocity.auth.entity.Role;
import com.bidvelocity.auth.entity.User;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtUtilTest {

    private static final String TEST_SECRET =
            "BidVelocitySecretKey2026ForAcademicDistributedSystemsEvaluationMustBeVeryLong32CharsMin";

    @Test
    void generatesAndValidatesTokenWithUserClaims() {
        JwtUtil jwtUtil = new JwtUtil(TEST_SECRET, 86400000L);
        User user = new User("seller1", "seller1@bidvelocity.io", "hashed", Role.ROLE_SELLER);
        user.setId(2L);

        String token = jwtUtil.generateToken(user);

        assertTrue(jwtUtil.validateToken(token));
        assertEquals("seller1", jwtUtil.extractUsername(token));
        assertEquals(2L, jwtUtil.extractUserId(token));
        assertEquals("ROLE_SELLER", jwtUtil.extractRole(token));
    }

    @Test
    void rejectsExpiredToken() {
        JwtUtil jwtUtil = new JwtUtil(TEST_SECRET, -1000L);
        User user = new User("buyer1", "buyer1@bidvelocity.io", "hashed", Role.ROLE_BUYER);
        user.setId(1L);

        String expiredToken = jwtUtil.generateToken(user);

        assertFalse(jwtUtil.validateToken(expiredToken));
    }
}
