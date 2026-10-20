package com.omnigestion.backend;

import com.omnigestion.backend.user.User;
import com.omnigestion.backend.user.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtAuthFilterTest {

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private JwtAuthFilter jwtAuthFilter;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void requestWithoutTokenShouldContinueUnauthenticated() throws Exception {
        // Arrange
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/users");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        // Act
        jwtAuthFilter.doFilter(request, response, chain);

        // Assert
        assertContinuedUnauthenticated(request, response, chain);
    }

    @Test
    void invalidTokenShouldContinueUnauthenticated() throws Exception {
        // Arrange
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/products");
        request.addHeader("Authorization", "Bearer garbage");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();
        when(jwtUtil.isTokenValid("garbage")).thenReturn(false);

        // Act
        jwtAuthFilter.doFilter(request, response, chain);

        // Assert
        assertContinuedUnauthenticated(request, response, chain);
    }

    @Test
    void validTokenOfActiveUserShouldAuthenticate() throws Exception {
        // Arrange
        MockHttpServletRequest request = requestWithToken();
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();
        when(userRepository.findById(5L)).thenReturn(Optional.of(user(true, false)));

        // Act
        jwtAuthFilter.doFilter(request, response, chain);

        // Assert
        assertEquals(200, response.getStatus());
        assertNotNull(chain.getRequest());
        assertEquals(5L, request.getAttribute("userId"));
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(authentication);
        assertTrue(authentication.isAuthenticated());
        assertEquals(5L, authentication.getPrincipal());
    }

    @Test
    void validTokenOfInactiveUserShouldContinueUnauthenticated() throws Exception {
        // Arrange
        MockHttpServletRequest request = requestWithToken();
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();
        when(userRepository.findById(5L)).thenReturn(Optional.of(user(false, false)));

        // Act
        jwtAuthFilter.doFilter(request, response, chain);

        // Assert
        assertContinuedUnauthenticated(request, response, chain);
    }

    @Test
    void validTokenOfDeletedUserShouldContinueUnauthenticated() throws Exception {
        // Arrange
        MockHttpServletRequest request = requestWithToken();
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();
        when(userRepository.findById(5L)).thenReturn(Optional.of(user(false, true)));

        // Act
        jwtAuthFilter.doFilter(request, response, chain);

        // Assert
        assertContinuedUnauthenticated(request, response, chain);
    }

    // The filter never rejects by itself: SecurityConfig decides whether the path needs authentication
    private void assertContinuedUnauthenticated(MockHttpServletRequest request, MockHttpServletResponse response,
                                                MockFilterChain chain) {
        assertEquals(200, response.getStatus());
        assertNotNull(chain.getRequest());
        assertNull(request.getAttribute("userId"));
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    private MockHttpServletRequest requestWithToken() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/products");
        request.addHeader("Authorization", "Bearer token");
        when(jwtUtil.isTokenValid("token")).thenReturn(true);
        when(jwtUtil.extractUserId("token")).thenReturn(5L);
        return request;
    }

    private User user(boolean active, boolean deleted) {
        User user = new User();
        user.setId(5L);
        user.setActive(active);
        user.setDeleted(deleted);
        return user;
    }

}
