package com.soa.payment_service.config;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class VNPayConfigTest {

    private final VNPayConfig vnPayConfig = new VNPayConfig();

    @Test
    void hmacSHA512_returnsDeterministic128HexString() {
        String hash1 = vnPayConfig.hmacSHA512("mySecretKey", "vnp_Amount=10000000&vnp_TxnRef=12345678");
        String hash2 = vnPayConfig.hmacSHA512("mySecretKey", "vnp_Amount=10000000&vnp_TxnRef=12345678");
        String different = vnPayConfig.hmacSHA512("otherKey", "vnp_Amount=10000000&vnp_TxnRef=12345678");

        assertEquals(128, hash1.length());
        assertEquals(hash1, hash2);
        assertNotEquals(hash1, different);
    }

    @Test
    void hmacSHA512_nullInputs_returnsEmptyString() {
        assertEquals("", vnPayConfig.hmacSHA512(null, "data"));
        assertEquals("", vnPayConfig.hmacSHA512("key", null));
    }

    @Test
    void getIpAddress_prefersXForwardedForElseRemoteAddr() {
        HttpServletRequest reqWithHeader = Mockito.mock(HttpServletRequest.class);
        when(reqWithHeader.getHeader("X-FORWARDED-FOR")).thenReturn("203.0.113.10");
        assertEquals("203.0.113.10", vnPayConfig.getIpAddress(reqWithHeader));

        HttpServletRequest reqDirect = Mockito.mock(HttpServletRequest.class);
        when(reqDirect.getHeader("X-FORWARDED-FOR")).thenReturn(null);
        when(reqDirect.getRemoteAddr()).thenReturn("127.0.0.1");
        assertEquals("127.0.0.1", vnPayConfig.getIpAddress(reqDirect));
    }

    @Test
    void getRandomNumber_returnsDigitsOfRequestedLength() {
        String num = vnPayConfig.getRandomNumber(8);
        assertEquals(8, num.length());
        assertTrue(num.matches("\\d{8}"));
    }
}
