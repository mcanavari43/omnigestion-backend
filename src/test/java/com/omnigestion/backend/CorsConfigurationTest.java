package com.omnigestion.backend;

import org.junit.jupiter.api.Test;
import org.springframework.core.env.MutablePropertySources;
import org.springframework.core.env.PropertySourcesPropertyResolver;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.PropertiesLoaderUtils;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.DefaultCorsProcessor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CorsConfigurationTest {

    private static final String DEMO_ORIGIN = "https://demo.omnigestion.app";

    @Test
    void preflightFromConfiguredDemoOriginShouldBeAllowed() throws Exception {
        // Arrange
        CorsConfiguration config = corsConfigFor("http://localhost:*, " + DEMO_ORIGIN);
        MockHttpServletRequest request = preflight(DEMO_ORIGIN);
        MockHttpServletResponse response = new MockHttpServletResponse();

        // Act
        boolean accepted = new DefaultCorsProcessor().processRequest(config, request, response);

        // Assert
        assertTrue(accepted);
        assertEquals(200, response.getStatus());
        assertEquals(DEMO_ORIGIN, response.getHeader("Access-Control-Allow-Origin"));
    }

    @Test
    void preflightFromUnlistedOriginShouldBeRejected() throws Exception {
        // Arrange
        CorsConfiguration config = corsConfigFor("http://localhost:*," + DEMO_ORIGIN);
        MockHttpServletRequest request = preflight("https://evil.example");
        MockHttpServletResponse response = new MockHttpServletResponse();

        // Act
        boolean accepted = new DefaultCorsProcessor().processRequest(config, request, response);

        // Assert
        assertFalse(accepted);
        assertEquals(403, response.getStatus());
    }

    @Test
    void defaultPatternsShouldAllowLocalhostDevServer() throws Exception {
        // Arrange: resolve the property default exactly as written in application.properties
        String raw = PropertiesLoaderUtils.loadProperties(new ClassPathResource("application.properties"))
                .getProperty("app.cors.allowed-origin-patterns");
        String defaults = new PropertySourcesPropertyResolver(new MutablePropertySources()).resolvePlaceholders(raw);
        CorsConfiguration config = corsConfigFor(defaults);
        MockHttpServletRequest request = preflight("http://localhost:4200");
        MockHttpServletResponse response = new MockHttpServletResponse();

        // Act
        boolean accepted = new DefaultCorsProcessor().processRequest(config, request, response);

        // Assert
        assertTrue(accepted);
        assertEquals("http://localhost:4200", response.getHeader("Access-Control-Allow-Origin"));
        assertFalse(config.getAllowedOriginPatterns().contains(DEMO_ORIGIN));
    }

    @Test
    void parseOriginPatternsShouldTrimAndIgnoreBlanks() {
        assertEquals(List.of("http://a", "https://b"), SecurityConfig.parseOriginPatterns(" http://a , ,https://b,"));
    }

    private CorsConfiguration corsConfigFor(String patterns) {
        SecurityConfig securityConfig = new SecurityConfig();
        ReflectionTestUtils.setField(securityConfig, "allowedOriginPatterns", patterns);
        MockHttpServletRequest lookup = new MockHttpServletRequest("OPTIONS", "/api/users/login");
        return securityConfig.corsConfigurationSource().getCorsConfiguration(lookup);
    }

    private MockHttpServletRequest preflight(String origin) {
        MockHttpServletRequest request = new MockHttpServletRequest("OPTIONS", "/api/users/login");
        request.addHeader("Origin", origin);
        request.addHeader("Access-Control-Request-Method", "POST");
        return request;
    }
}
