package edu.augustana.nextup.controller;

import edu.augustana.nextup.dto.CourtResponseDto;
import edu.augustana.nextup.model.ScheduleBlock;
import edu.augustana.nextup.repository.ScheduleBlockRepository;
import edu.augustana.nextup.service.CourtService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.time.Duration;
import java.time.Instant;

@RestController
@RequestMapping("/api/courts")
public class CourtController {

    private final CourtService courtService;
    private final ScheduleBlockRepository scheduleBlockRepository;

    public CourtController(CourtService courtService, ScheduleBlockRepository scheduleBlockRepository) {
        this.courtService = courtService;
        this.scheduleBlockRepository = scheduleBlockRepository;
    }

    @GetMapping
    public List<CourtResponseDto> listCourts(@RequestParam(required = false) String sport) {
        return courtService.listCourts(sport);
    }

    // Backs the "view full schedule" tap-through from a booked/in-session court card
    @GetMapping("/{courtId}/schedule")
    public List<ScheduleBlock> getSchedule(@PathVariable String courtId) {
        Instant now = Instant.now();
        Instant weekAhead = now.plus(Duration.ofDays(7));
        return scheduleBlockRepository.findByCourtIdOrderByStartTimeAsc(courtId).stream()
                .filter(block -> block.getStartTime() != null && block.getEndTime() != null)
                .filter(block -> block.getStartTime().isBefore(weekAhead) && block.getEndTime().isAfter(now))
                .toList();
    }
}
