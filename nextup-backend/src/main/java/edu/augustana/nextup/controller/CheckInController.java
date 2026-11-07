package edu.augustana.nextup.controller;

import edu.augustana.nextup.model.CheckIn;
import edu.augustana.nextup.service.CheckInService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
public class CheckInController {

    private final CheckInService checkInService;

    public CheckInController(CheckInService checkInService) {
        this.checkInService = checkInService;
    }

    @PostMapping("/api/courts/{courtId}/checkins")
    public CheckIn checkIn(@PathVariable String courtId, Authentication authentication) {
        return checkInService.checkIn(courtId, (String) authentication.getPrincipal());
    }

    @DeleteMapping("/api/checkins/{checkinId}")
    public ResponseEntity<?> checkOut(@PathVariable String checkinId, Authentication authentication) {
        boolean checkedOut = checkInService.checkOut(checkinId, (String) authentication.getPrincipal());
        return checkedOut ? ResponseEntity.ok(Map.of("success", (Object) true))
                : ResponseEntity.status(404).body(Map.of("message", "Check-in not found."));
    }
}
