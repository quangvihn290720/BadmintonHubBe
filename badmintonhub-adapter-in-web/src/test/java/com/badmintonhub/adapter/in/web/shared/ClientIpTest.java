package com.badmintonhub.adapter.in.web.shared;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ClientIpTest {

    @Test
    void prefersCloudflareHeaderSetByOurNginx() {
        final MockHttpServletRequest request = request();
        request.addHeader("CF-Connecting-IP", "203.0.113.1");
        request.addHeader("X-Real-IP", "203.0.113.2");

        assertEquals("203.0.113.1", ClientIp.of(request));
    }

    @Test
    void fallsBackToXRealIp() {
        final MockHttpServletRequest request = request();
        request.addHeader("X-Real-IP", " 203.0.113.2 ");

        assertEquals("203.0.113.2", ClientIp.of(request));
    }

    @Test
    void fallsBackToRemoteAddress() {
        assertEquals("10.0.0.5", ClientIp.of(request()));
    }

    @Test
    void ignoresOverlongHeaderValues() {
        final MockHttpServletRequest request = request();
        request.addHeader("CF-Connecting-IP", "x".repeat(46));

        assertEquals("10.0.0.5", ClientIp.of(request));
    }

    private static MockHttpServletRequest request() {
        final MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("10.0.0.5");
        return request;
    }
}
