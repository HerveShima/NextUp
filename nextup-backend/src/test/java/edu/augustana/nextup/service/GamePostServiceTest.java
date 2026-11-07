package edu.augustana.nextup.service;

import edu.augustana.nextup.dto.CreateGamePostDto;
import edu.augustana.nextup.model.GamePost;
import edu.augustana.nextup.model.Court;
import edu.augustana.nextup.model.User;
import edu.augustana.nextup.repository.CourtRepository;
import edu.augustana.nextup.repository.GamePostRepository;
import edu.augustana.nextup.repository.UserRepository;
import edu.augustana.nextup.repository.ScheduleBlockRepository;
import edu.augustana.nextup.repository.CheckInRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GamePostServiceTest {
    @Mock GamePostRepository gamePosts;
    @Mock UserRepository users;
    @Mock CourtRepository courts;
    @Mock ScheduleBlockRepository scheduleBlocks;
    @Mock CheckInRepository checkIns;
    private GamePostService service;

    @org.junit.jupiter.api.BeforeEach
    void setUp() {
        service = new GamePostService(gamePosts, users, courts,
                new CourtReservationService(gamePosts, scheduleBlocks), checkIns, new CourtHoursService());
    }

    @Test
    void createRejectsAnOverlappingGameForCreator() {
        String userId = "user-1";
        Instant start = validGameStart();
        GamePost existing = game(userId, start.minusSeconds(1_800), start.plusSeconds(1_800));
        when(users.findById(userId)).thenReturn(Optional.of(new User()));
        when(users.save(any(User.class))).thenAnswer(call -> call.getArgument(0));
        Court court = new Court();
        court.setSportType("basketball");
        when(courts.findById("court-1")).thenReturn(Optional.of(court));
        when(courts.save(any(Court.class))).thenAnswer(call -> call.getArgument(0));
        when(gamePosts.findByParticipantIdsContainingOrderByStartTimeAsc(userId)).thenReturn(List.of(existing));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.create(create(start), userId));

        assertEquals(409, error.getStatusCode().value());
        verify(gamePosts, never()).save(any(GamePost.class));
    }

    @Test
    void joiningAgainIsIdempotent() {
        String userId = "user-1";
        GamePost post = game(userId, Instant.now().plusSeconds(3_600), Instant.now().plusSeconds(7_200));
        when(users.findById(userId)).thenReturn(Optional.of(new User()));
        when(users.save(any(User.class))).thenAnswer(call -> call.getArgument(0));
        when(gamePosts.findById("game-1")).thenReturn(Optional.of(post));

        assertSame(post, service.join("game-1", userId));
        verify(gamePosts, never()).save(any(GamePost.class));
    }

    @Test
    void creatorCancellationKeepsPostAndMarksItCancelled() {
        String userId = "creator-1";
        GamePost post = game(userId, Instant.now().plusSeconds(3_600), Instant.now().plusSeconds(7_200));
        when(users.findById(userId)).thenReturn(Optional.of(new User()));
        when(users.save(any(User.class))).thenAnswer(call -> call.getArgument(0));
        when(gamePosts.findById("game-1")).thenReturn(Optional.of(post));

        service.delete("game-1", userId);

        assertEquals("cancelled", post.getStatus());
        assertNotNull(post.getCancelledAt());
        verify(gamePosts).save(post);
        verify(gamePosts, never()).delete(any(GamePost.class));
    }

    @Test
    void creatorCannotCancelGameAfterItStarts() {
        String userId = "creator-1";
        GamePost post = game(userId, Instant.now().minusSeconds(60), Instant.now().plusSeconds(5_340));
        when(users.findById(userId)).thenReturn(Optional.of(new User()));
        when(users.save(any(User.class))).thenAnswer(call -> call.getArgument(0));
        when(gamePosts.findById("game-1")).thenReturn(Optional.of(post));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.delete("game-1", userId));

        assertEquals(409, error.getStatusCode().value());
        assertTrue(error.getReason().contains("already started"));
        verify(gamePosts, never()).save(any(GamePost.class));
    }

    private static CreateGamePostDto create(Instant start) {
        CreateGamePostDto body = new CreateGamePostDto();
        body.setCourtId("court-1");
        body.setSport("basketball");
        body.setStartTime(start);
        body.setDurationMinutes(90);
        body.setPlayersNeeded(4);
        body.setComfortLevel("casual");
        return body;
    }

    private static Instant validGameStart() {
        java.time.ZonedDateTime local = java.time.Instant.now().atZone(CourtHoursService.ZONE)
                .plusDays(1).withHour(12).withMinute(0).withSecond(0).withNano(0);
        return local.toInstant();
    }

    private static GamePost game(String userId, Instant start, Instant end) {
        GamePost post = new GamePost();
        post.setId("game-1");
        post.setCreatorId(userId);
        post.setParticipantIds(new java.util.ArrayList<>(List.of(userId)));
        post.setStartTime(start);
        post.setEndTime(end);
        post.setDurationMinutes(90);
        post.setPlayersNeeded(4);
        post.setStatus("open");
        return post;
    }
}
