package edu.augustana.nextup.service;

import edu.augustana.nextup.model.GamePost;
import edu.augustana.nextup.model.ScheduleBlock;
import edu.augustana.nextup.repository.GamePostRepository;
import edu.augustana.nextup.repository.ScheduleBlockRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Comparator;
import java.util.Optional;
import java.util.Objects;

/** Shared source of truth for scheduled blocks and games that reserve a physical court. */
@Service
public class CourtReservationService {
    private final GamePostRepository gamePostRepository;
    private final ScheduleBlockRepository scheduleBlockRepository;

    public CourtReservationService(GamePostRepository gamePostRepository,
                                   ScheduleBlockRepository scheduleBlockRepository) {
        this.gamePostRepository = gamePostRepository;
        this.scheduleBlockRepository = scheduleBlockRepository;
    }

    public Optional<ScheduleBlock> nextReservation(String courtId, Instant now) {
        Optional<ScheduleBlock> block = scheduleBlockRepository
                .findFirstByCourtIdAndEndTimeAfterOrderByStartTimeAsc(courtId, now);
        Optional<ScheduleBlock> game = gamePostRepository.findUpcomingOrLive(now).stream()
                .filter(post -> courtId.equals(post.getCourtId()) && isOpen(post))
                .filter(post -> effectiveEnd(post).isAfter(now))
                .min(Comparator.comparing(GamePost::getStartTime))
                .map(CourtReservationService::asScheduleBlock);
        if (block.isEmpty()) return game;
        if (game.isEmpty()) return block;
        return block.get().getStartTime().isBefore(game.get().getStartTime()) ? block : game;
    }

    public Optional<ScheduleBlock> conflict(String courtId, Instant start, Instant end, String ignoredGameId) {
        return conflict(courtId, start, end, "full", ignoredGameId);
    }

    /** A full-court request conflicts with either half; half-court requests may coexist on opposite sides. */
    public Optional<ScheduleBlock> conflict(String courtId, Instant start, Instant end,
                                             String requestedArea, String ignoredGameId) {
        Optional<ScheduleBlock> block = scheduleBlockRepository.findByCourtIdOrderByStartTimeAsc(courtId).stream()
                .filter(item -> overlaps(start, end, item.getStartTime(), item.getEndTime()))
                .filter(item -> areasConflict(requestedArea, item.getCourtArea()))
                .findFirst();
        Optional<ScheduleBlock> game = gamePostRepository.findUpcomingOrLive(start).stream()
                .filter(post -> !Objects.equals(post.getId(), ignoredGameId))
                .filter(post -> courtId.equals(post.getCourtId()) && isOpen(post))
                .filter(post -> overlaps(start, end, post.getStartTime(), effectiveEnd(post)))
                .filter(post -> areasConflict(requestedArea, post.getCourtArea()))
                .min(Comparator.comparing(GamePost::getStartTime))
                .map(CourtReservationService::asScheduleBlock);
        if (block.isEmpty()) return game;
        if (game.isEmpty()) return block;
        return block.get().getStartTime().isBefore(game.get().getStartTime()) ? block : game;
    }

    public Optional<String> availableHalf(String courtId, Instant start, Instant end) {
        for (String area : java.util.List.of("half_a", "half_b")) {
            if (conflict(courtId, start, end, area, null).isEmpty()) return Optional.of(area);
        }
        return Optional.empty();
    }

    private static boolean areasConflict(String requested, String existing) {
        String left = requested == null ? "full" : requested;
        String right = existing == null ? "full" : existing;
        if ("full".equals(left) || "full".equals(right)) return true;
        return left.equals(right);
    }

    private static boolean overlaps(Instant start, Instant end, Instant otherStart, Instant otherEnd) {
        return otherStart != null && otherEnd != null && start.isBefore(otherEnd) && otherStart.isBefore(end);
    }

    private static Instant effectiveEnd(GamePost post) {
        if (post.getEndTime() != null) return post.getEndTime();
        int minutes = post.getDurationMinutes() == null ? 90 : post.getDurationMinutes();
        return post.getStartTime().plusSeconds(minutes * 60L);
    }

    private static boolean isOpen(GamePost post) {
        return post.getStatus() == null || "open".equals(post.getStatus());
    }

    private static ScheduleBlock asScheduleBlock(GamePost post) {
        ScheduleBlock block = new ScheduleBlock();
        block.setCourtId(post.getCourtId());
        block.setStartTime(post.getStartTime());
        block.setEndTime(effectiveEnd(post));
        block.setEventName(post.getSport() + " game");
        block.setCourtArea(post.getCourtArea());
        return block;
    }
}
