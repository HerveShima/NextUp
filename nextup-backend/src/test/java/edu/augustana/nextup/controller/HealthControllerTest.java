package edu.augustana.nextup.controller;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HealthControllerTest {

    @Test
    void healthReturnsOkWithoutInternalDetail() {
        var body = new HealthController().health();
        assertEquals("ok", body.get("status"));
        assertEquals("nextup-backend", body.get("service"));
        assertEquals(2, body.size());
    }
}
