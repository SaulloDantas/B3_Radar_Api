package com.example.b3_radar_api.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class SecurityHeadersFilterTest {

    @Test
    void deveAdicionarHstsApenasEmConexaoSeguraQuandoHabilitado() throws Exception {
        SecurityHeadersFilter filter = new SecurityHeadersFilter(new TlsProperties(true, Duration.ofDays(30)));

        MockHttpServletRequest http = new MockHttpServletRequest("GET", "/api/status");
        http.setSecure(false);
        MockHttpServletResponse httpResponse = new MockHttpServletResponse();
        filter.doFilter(http, httpResponse, new MockFilterChain());

        MockHttpServletRequest https = new MockHttpServletRequest("GET", "/api/status");
        https.setSecure(true);
        MockHttpServletResponse httpsResponse = new MockHttpServletResponse();
        filter.doFilter(https, httpsResponse, new MockFilterChain());

        assertThat(httpResponse.getHeader("Strict-Transport-Security")).isNull();
        assertThat(httpsResponse.getHeader("Strict-Transport-Security")).isEqualTo("max-age=2592000");
        assertThat(httpsResponse.getHeader("X-Content-Type-Options")).isEqualTo("nosniff");
        assertThat(httpsResponse.getHeader("Referrer-Policy")).isEqualTo("no-referrer");
        assertThat(httpsResponse.getHeader("X-Frame-Options")).isEqualTo("DENY");
    }

    @Test
    void naoDeveAdicionarHstsQuandoDesabilitado() throws Exception {
        SecurityHeadersFilter filter = new SecurityHeadersFilter(new TlsProperties(false, Duration.ofDays(365)));
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/status");
        request.setSecure(true);
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertThat(response.getHeader("Strict-Transport-Security")).isNull();
        assertThat(response.getHeader("X-Content-Type-Options")).isEqualTo("nosniff");
    }
}
