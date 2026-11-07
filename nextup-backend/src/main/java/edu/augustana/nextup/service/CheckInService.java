package edu.augustana.nextup.service;

import edu.augustana.nextup.model.CheckIn;
import edu.augustana.nextup.model.Court;
import edu.augustana.nextup.model.QueueEntry;
import edu.augustana.nextup.repository.CheckInRepository;
import edu.augustana.nextup.repository.CourtRepository;
import edu.augustana.nextup.repository.QueueEntryRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Objects;

@Service
public class CheckInService {
    private static final long CHECKIN_DURATION_MINUTES = 120;

    private final CheckInRepository checkInRepository;
    private final CourtRepository courtRepository;
    private final QueueEntryRepository queueEntryRepository;
    private final CourtReservationService courtReservationService;
    private final PlayerScheduleService playerScheduleService;
    private final CourtHoursService courtHoursService;

    public CheckInService(CheckInRepository checkInRepository, CourtRepository courtRepository,
                          QueueEntryRepository queueEntryRepository, CourtReservationService courtReservationService,
                          PlayerScheduleService playerScheduleService, CourtHoursService courtHoursService) {
        this.checkInRepository = checkInRepository;
        this.courtRepository = courtRepository;
        this.queueEntryRepository = queueEntryRepository;
        this.courtReservationService = courtReservationService;
        this.playerScheduleService = playerScheduleService;
        this.courtHoursService = courtHoursService;
    }

    @Transactional
    public CheckIn checkIn(String courtId, String userId) {
        Court court = courtRepository.findById(courtId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Court not found."));
        courtRepository.save(court); // versioned write serializes this admission with queue admissions
        Instant now = Instant.now();
        if (!courtHoursService.isOpen(now)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "PepsiCo Rec Gym is closed. Today’s hours are " + courtHoursService.todayHours(now) + ".");
        }
        Instant checkInEnd = min(now.plusSeconds(CHECKIN_DURATION_MINUTES * 60), courtHoursService.closingAt(now));
        if (playerScheduleService.hasGameDuring(userId, now, checkInEnd)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "You’re already signed up for a game during this time. You don’t need a separate court check-in.");
        }
        courtReservationService.conflict(courtId, now, checkInEnd, null)
                .ifPresent(block -> { throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "This court is reserved during your check-in window."); });

        if (!checkInRepository.findByUserIdAndExpiresAtAfter(userId, now).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You already have an active court check-in.");
        }

        long occupied = checkInRepository.countByCourtIdAndExpiresAtAfter(courtId, now);
        long reserved = queueEntryRepository.findByCourtIdOrderByJoinedAtAsc(courtId).stream()
                .filter(entry -> reservesSpot(entry, now)).count();
        if (occupied + reserved >= court.getCapacity()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This court is full. Join the queue for a spot.");
        }

        CheckIn checkIn = new CheckIn();
        checkIn.setUserId(userId);
        checkIn.setCourtId(courtId);
        checkIn.setCheckedInAt(now);
        checkIn.setExpiresAt(checkInEnd);
        return checkInRepository.save(checkIn);
    }

    @Transactional
    public boolean checkOut(String checkinId, String userId) {
        CheckIn checkIn = checkInRepository.findById(checkinId)
                .filter(value -> Objects.equals(value.getUserId(), userId))
                .orElse(null);
        if (checkIn == null) return false;
        courtRepository.findById(checkIn.getCourtId()).ifPresent(courtRepository::save);
        checkInRepository.delete(checkIn);
        return true;
    }

    private static boolean reservesSpot(QueueEntry entry, Instant now) {
        return ("confirmed".equals(entry.getStatus()) && entry.getArrivalDeadline() != null
                && now.isBefore(entry.getArrivalDeadline()))
                || ("waiting".equals(entry.getStatus()) && entry.getConfirmDeadline() != null
                && now.isBefore(entry.getConfirmDeadline()));
    }

    private static Instant min(Instant first, Instant second) {
        return first.isBefore(second) ? first : second;
    }
}
