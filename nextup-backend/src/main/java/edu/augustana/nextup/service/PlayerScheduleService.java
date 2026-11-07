package edu.augustana.nextup.service;

import edu.augustana.nextup.model.GamePost;
import edu.augustana.nextup.repository.GamePostRepository;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

@Service
public class PlayerScheduleService {
    private final GamePostRepository gamePostRepository;

    public PlayerScheduleService(GamePostRepository gamePostRepository) {
        this.gamePostRepository = gamePostRepository;
    }

    public boolean hasGameDuring(String userId, Instant start, Instant end) {
        return gamePostRepository.findByParticipantIdsContainingOrderByStartTimeAsc(userId).stream()
                .filter(post -> post.getStatus() == null || "open".equals(post.getStatus()))
                .filter(post -> post.getStartTime() != null)
                .anyMatch(post -> post.getStartTime().isBefore(end) && effectiveEnd(post).isAfter(start));
    }

    private static Instant effectiveEnd(GamePost post) {
        if (post.getEndTime() != null) return post.getEndTime();
        int minutes = post.getDurationMinutes() == null ? 90 : post.getDurationMinutes();
        return post.getStartTime().plus(Duration.ofMinutes(minutes));
    }
}
