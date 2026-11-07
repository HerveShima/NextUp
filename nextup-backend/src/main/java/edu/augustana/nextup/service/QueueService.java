package edu.augustana.nextup.service;

import edu.augustana.nextup.dto.JoinQueueDto;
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
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

@Service
public class QueueService {
    private static final long CONFIRM_WINDOW_MINUTES = 10;
    private static final long ARRIVAL_WINDOW_MINUTES = 15;
    private static final long EXTENSION_MINUTES = 5;
    private static final long CHECKIN_DURATION_HOURS = 2;

    private final QueueEntryRepository queueEntryRepository;
    private final CheckInRepository checkInRepository;
    private final CourtRepository courtRepository;
    private final CourtReservationService courtReservationService;
    private final PlayerScheduleService playerScheduleService;
    private final CourtHoursService courtHoursService;

    public QueueService(QueueEntryRepository queueEntryRepository, CheckInRepository checkInRepository,
                        CourtRepository courtRepository, CourtReservationService courtReservationService,
                        PlayerScheduleService playerScheduleService, CourtHoursService courtHoursService) {
        this.queueEntryRepository = queueEntryRepository;
        this.checkInRepository = checkInRepository;
        this.courtRepository = courtRepository;
        this.courtReservationService = courtReservationService;
        this.playerScheduleService = playerScheduleService;
        this.courtHoursService = courtHoursService;
    }

    @Transactional
    public QueueEntry join(String courtId, JoinQueueDto body, String userId) {
        Court court = findCourt(courtId);
        lockCourt(court);
        refreshCourt(court);
        Instant now = Instant.now();
        if (!courtHoursService.isOpen(now)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "PepsiCo Rec Gym is closed. Today’s hours are " + courtHoursService.todayHours(now) + ".");
        }
        Instant queueEnd = min(now.plusSeconds(CHECKIN_DURATION_HOURS * 60 * 60), courtHoursService.closingAt(now));
        if (playerScheduleService.hasGameDuring(userId, now, queueEnd)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "You’re already signed up for a game during this time. You can join a court line after it ends.");
        }
        courtReservationService.conflict(courtId, now, queueEnd, null)
                .ifPresent(block -> { throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "This court is reserved soon and cannot accept new queue entries."); });
        if (!checkInRepository.findByUserIdAndExpiresAtAfter(userId, Instant.now()).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Check out of your active court before joining another line.");
        }
        List<QueueEntry> existing = queueEntryRepository.findByUserIdOrderByJoinedAtDesc(userId);
        if (existing.stream().anyMatch(entry -> courtId.equals(entry.getCourtId()) && isActive(entry))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You already have an active entry for this court.");
        }

        QueueEntry entry = new QueueEntry();
        entry.setUserId(userId);
        entry.setCourtId(courtId);
        entry.setJoinedAt(now);
        entry.setEarliestAvailableAt(body != null && body.getEarliestAvailableAt() != null
                ? body.getEarliestAvailableAt() : now);
        entry.setStatus("waiting");
        entry.setPosition((int) queueEntryRepository.findByCourtIdOrderByJoinedAtAsc(courtId).stream()
                .filter(item -> "waiting".equals(item.getStatus())).count() + 1);
        QueueEntry saved = queueEntryRepository.save(entry);
        refreshCourt(court);
        return queueEntryRepository.findById(saved.getId()).orElse(saved);
    }

    @Transactional
    public List<QueueEntry> mine(String userId) {
        queueEntryRepository.findByUserIdOrderByJoinedAtDesc(userId).stream()
                .map(QueueEntry::getCourtId).filter(Objects::nonNull).distinct()
                .forEach(courtId -> courtRepository.findById(courtId).ifPresent(court -> {
                    lockCourt(court);
                    refreshCourt(court);
                }));
        return queueEntryRepository.findByUserIdOrderByJoinedAtDesc(userId).stream()
                .filter(QueueService::isActive).toList();
    }

    @Transactional
    public QueueEntry confirm(String id, String userId) {
        QueueEntry entry = findOwned(id, userId);
        Court court = findCourt(entry.getCourtId());
        lockCourt(court);
        refreshCourt(court);
        entry = findOwned(id, userId);
        Instant now = Instant.now();
        if (!courtHoursService.isOpen(now)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "PepsiCo Rec Gym is closed. Today’s hours are " + courtHoursService.todayHours(now) + ".");
        }
        if (!"waiting".equals(entry.getStatus()) || entry.getConfirmDeadline() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No spot is currently being offered for this entry.");
        }
        if (!now.isBefore(entry.getConfirmDeadline())) {
            entry.setStatus("expired");
            queueEntryRepository.save(entry);
            refreshCourt(court);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The confirmation window has expired.");
        }
        if (entry.getEarliestAvailableAt() != null && now.isBefore(entry.getEarliestAvailableAt())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You are not available yet.");
        }
        entry.setStatus("confirmed");
        entry.setArrivalDeadline(now.plusSeconds(ARRIVAL_WINDOW_MINUTES * 60));
        QueueEntry saved = queueEntryRepository.save(entry);
        refreshCourt(court);
        return saved;
    }

    @Transactional
    public QueueEntry extend(String id, String userId) {
        QueueEntry entry = findOwned(id, userId);
        Court court = findCourt(entry.getCourtId());
        lockCourt(court);
        refreshCourt(court);
        entry = findOwned(id, userId);
        Instant now = Instant.now();
        if (!"confirmed".equals(entry.getStatus()) || entry.getArrivalDeadline() == null
                || !now.isBefore(entry.getArrivalDeadline())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "There is no active arrival deadline to extend.");
        }
        if (entry.isExtensionUsed()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The one-time extension has already been used.");
        }
        entry.setArrivalDeadline(min(entry.getArrivalDeadline().plusSeconds(EXTENSION_MINUTES * 60),
                courtHoursService.closingAt(now)));
        entry.setExtensionUsed(true);
        return queueEntryRepository.save(entry);
    }

    @Transactional
    public QueueEntry checkIn(String id, String userId) {
        QueueEntry entry = findOwned(id, userId);
        Court court = findCourt(entry.getCourtId());
        lockCourt(court);
        refreshCourt(court);
        entry = findOwned(id, userId);
        Instant now = Instant.now();
        if (!courtHoursService.isOpen(now)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "PepsiCo Rec Gym is closed. Today’s hours are " + courtHoursService.todayHours(now) + ".");
        }
        Instant checkInEnd = min(now.plusSeconds(CHECKIN_DURATION_HOURS * 60 * 60), courtHoursService.closingAt(now));
        if (playerScheduleService.hasGameDuring(userId, now, checkInEnd)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "You’re already signed up for a game during this time. You don’t need a separate court check-in.");
        }
        if (!"confirmed".equals(entry.getStatus()) || entry.getArrivalDeadline() == null
                || !now.isBefore(entry.getArrivalDeadline())) {
            if ("confirmed".equals(entry.getStatus()) && entry.getArrivalDeadline() != null
                    && !now.isBefore(entry.getArrivalDeadline())) {
                entry.setStatus("expired");
                queueEntryRepository.save(entry);
                refreshCourt(court);
            }
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This queue entry is not within an active check-in window.");
        }
        if (!checkInRepository.findByUserIdAndExpiresAtAfter(userId, now).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You already have an active court check-in.");
        }

        courtReservationService.conflict(entry.getCourtId(), now, checkInEnd, null)
                .ifPresent(block -> { throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "This court is reserved during your check-in window."); });

        CheckIn checkIn = new CheckIn();
        checkIn.setUserId(userId);
        checkIn.setCourtId(entry.getCourtId());
        checkIn.setCheckedInAt(now);
        checkIn.setExpiresAt(min(now.plusSeconds(CHECKIN_DURATION_HOURS * 60 * 60), courtHoursService.closingAt(now)));
        checkInRepository.save(checkIn);

        entry.setStatus("checked_in");
        QueueEntry saved = queueEntryRepository.save(entry);
        refreshCourt(court);
        return saved;
    }

    @Transactional
    public void leave(String id, String userId) {
        QueueEntry entry = findOwned(id, userId);
        Court court = courtRepository.findById(entry.getCourtId()).orElse(null);
        if (court != null) lockCourt(court);
        queueEntryRepository.delete(entry);
        if (court != null) refreshCourt(court);
    }

    private void refreshCourt(Court court) {
        Instant now = Instant.now();
        boolean facilityOpen = courtHoursService.isOpen(now);
        List<QueueEntry> entries = queueEntryRepository.findByCourtIdOrderByJoinedAtAsc(court.getId());
        Instant refreshEnd = facilityOpen
                ? min(now.plusSeconds(CHECKIN_DURATION_HOURS * 60 * 60), courtHoursService.closingAt(now))
                : now.plusSeconds(CHECKIN_DURATION_HOURS * 60 * 60);
        boolean reservedSoon = !facilityOpen || courtReservationService.conflict(court.getId(), now,
                refreshEnd, null).isPresent();
        for (QueueEntry entry : entries) {
            if ("waiting".equals(entry.getStatus()) && entry.getConfirmDeadline() != null
                    && !now.isBefore(entry.getConfirmDeadline())) {
                entry.setStatus("expired");
                queueEntryRepository.save(entry);
            } else if (reservedSoon && "waiting".equals(entry.getStatus()) && entry.getConfirmDeadline() != null) {
                entry.setConfirmDeadline(null);
                queueEntryRepository.save(entry);
            } else if ("confirmed".equals(entry.getStatus()) && entry.getArrivalDeadline() != null
                    && !now.isBefore(entry.getArrivalDeadline())) {
                entry.setStatus("expired");
                queueEntryRepository.save(entry);
            } else if (reservedSoon && "confirmed".equals(entry.getStatus())) {
                entry.setStatus("waiting");
                entry.setArrivalDeadline(null);
                entry.setConfirmDeadline(null);
                queueEntryRepository.save(entry);
            }
        }

        entries = queueEntryRepository.findByCourtIdOrderByJoinedAtAsc(court.getId());
        long occupied = checkInRepository.countByCourtIdAndExpiresAtAfter(court.getId(), now);
        long reserved = entries.stream().filter(entry ->
                ("confirmed".equals(entry.getStatus()) && entry.getArrivalDeadline() != null
                        && now.isBefore(entry.getArrivalDeadline()))
                || ("waiting".equals(entry.getStatus()) && entry.getConfirmDeadline() != null
                        && now.isBefore(entry.getConfirmDeadline()))).count();
        long openSpots = reservedSoon ? 0 : Math.max(0, court.getCapacity() - occupied - reserved);
        List<QueueEntry> eligible = entries.stream()
                .filter(entry -> "waiting".equals(entry.getStatus()))
                .filter(entry -> entry.getEarliestAvailableAt() == null || !entry.getEarliestAvailableAt().isAfter(now))
                .sorted(Comparator.comparing(QueueEntry::getJoinedAt, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
        for (QueueEntry entry : eligible) {
            if (openSpots <= 0) break;
            if (entry.getConfirmDeadline() == null) {
                entry.setConfirmDeadline(min(now.plusSeconds(CONFIRM_WINDOW_MINUTES * 60), courtHoursService.closingAt(now)));
                queueEntryRepository.save(entry);
                openSpots--;
            }
        }

        int position = 1;
        for (QueueEntry entry : queueEntryRepository.findByCourtIdOrderByJoinedAtAsc(court.getId())) {
            if ("waiting".equals(entry.getStatus())) {
                entry.setPosition(position++);
                queueEntryRepository.save(entry);
            }
        }
    }

    /** Every capacity-changing transaction writes the same versioned court document first. */
    private void lockCourt(Court court) {
        courtRepository.save(court);
    }

    private Court findCourt(String id) {
        return courtRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Court not found."));
    }

    private QueueEntry findOwned(String id, String userId) {
        return queueEntryRepository.findById(id)
                .filter(entry -> Objects.equals(entry.getUserId(), userId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Queue entry not found."));
    }

    private static boolean isActive(QueueEntry entry) {
        return !"expired".equals(entry.getStatus()) && !"checked_in".equals(entry.getStatus());
    }

    private static Instant min(Instant first, Instant second) {
        return first.isBefore(second) ? first : second;
    }
}
