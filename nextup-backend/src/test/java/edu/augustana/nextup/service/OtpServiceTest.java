package edu.augustana.nextup.service;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;

class OtpServiceTest {
    @Test
    void validCodeCanOnlyBeUsedOnceAndEmailMatchingIsCaseInsensitive() {
        OtpService service = new OtpService();
        String code = service.generateAndStoreOtp("Player@Augustana.edu");

        assertTrue(service.consumeIfValid("player@augustana.edu", code));
        assertFalse(service.consumeIfValid("player@augustana.edu", code));
    }

    @Test
    void fiveIncorrectCodesInvalidateTheCurrentCode() {
        OtpService service = new OtpService();
        String code = service.generateAndStoreOtp("player@augustana.edu");

        for (int attempt = 0; attempt < 5; attempt++) {
            assertFalse(service.consumeIfValid("player@augustana.edu", "incorrect"));
        }
        assertFalse(service.consumeIfValid("player@augustana.edu", code));
    }

    @Test
    void limitsCodeRequestsPerEmail() {
        OtpService service = new OtpService();
        service.generateAndStoreOtp("player@augustana.edu");
        service.generateAndStoreOtp("player@augustana.edu");
        service.generateAndStoreOtp("player@augustana.edu");

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.generateAndStoreOtp("player@augustana.edu"));
        assertEquals(429, error.getStatusCode().value());
    }
}
