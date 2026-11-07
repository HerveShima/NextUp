package edu.augustana.nextup.service;

import edu.augustana.nextup.dto.CourtResponseDto;
import edu.augustana.nextup.model.Court;
import edu.augustana.nextup.model.ScheduleBlock;
import edu.augustana.nextup.repository.CheckInRepository;
import edu.augustana.nextup.repository.CourtRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class CourtService {

    private final CourtRepository courtRepository;
    private final CheckInRepository checkInRepository;
    private final CourtReservationService courtReservationService;
    private final CourtHoursService courtHoursService;

    public CourtService(CourtRepository courtRepository,
                         CheckInRepository checkInRepository,
                         CourtReservationService courtReservationService,
                         CourtHoursService courtHoursService) {
        this.courtRepository = courtRepository;
        this.checkInRepository = checkInRepository;
        this.courtReservationService = courtReservationService;
        this.courtHoursService = courtHoursService;
    }

    public List<CourtResponseDto> listCourts(String sportFilter) {
        List<Court> courts = (sportFilter == null || sportFilter.isBlank())
                ? courtRepository.findAll()
                : courtRepository.findBySportType(sportFilter);

        return courts.stream().map(this::toDto).collect(Collectors.toList());
    }

    private CourtResponseDto toDto(Court court) {
        Instant now = Instant.now();

        // Computed on read, not stored — avoids a cached counter silently drifting out of sync (PRD tradeoff 9b)
        long occupancy = checkInRepository.countByCourtIdAndExpiresAtAfter(court.getId(), now);

        Optional<ScheduleBlock> relevant = courtReservationService.nextReservation(court.getId(), now);

        String scheduleStatus = "open";
        ScheduleBlock block = relevant.orElse(null);
        if (!courtHoursService.isOpen(now)) {
            scheduleStatus = "closed";
        } else if (block != null) {
            // Before the block starts: "booked". Once it's started: "in_session". (PRD section 6, schedule overlay logic)
            scheduleStatus = block.getStartTime() != null && now.isBefore(block.getStartTime()) ? "booked" : "in_session";
        }

        return new CourtResponseDto(
                court.getId(),
                court.getName(),
                court.getSportType(),
                court.getCapacity(),
                occupancy,
                scheduleStatus,
                block,
                courtHoursService.isOpen(now),
                courtHoursService.todayHours(now),
                courtHoursService.weeklyHours()
        );
    }
}
