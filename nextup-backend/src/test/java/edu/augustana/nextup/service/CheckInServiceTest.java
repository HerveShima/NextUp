package edu.augustana.nextup.service;

import edu.augustana.nextup.model.Court;
import edu.augustana.nextup.repository.CheckInRepository;
import edu.augustana.nextup.repository.CourtRepository;
import edu.augustana.nextup.repository.QueueEntryRepository;
import edu.augustana.nextup.repository.GamePostRepository;
import edu.augustana.nextup.repository.ScheduleBlockRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CheckInServiceTest {
    @Mock CheckInRepository checkIns;
    @Mock CourtRepository courts;
    @Mock QueueEntryRepository queue;
    @Mock GamePostRepository gamePosts;
    @Mock ScheduleBlockRepository scheduleBlocks;

    @Test
    void directCheckInRejectsWhenActiveCheckInsFillCapacity() {
        CheckInService service = new CheckInService(checkIns, courts, queue,
                new CourtReservationService(gamePosts, scheduleBlocks), new PlayerScheduleService(gamePosts),
                openGymHours());
        Court court = new Court();
        court.setId("court-1");
        court.setCapacity(1);
        when(courts.findById("court-1")).thenReturn(Optional.of(court));
        when(courts.save(court)).thenReturn(court);
        when(checkIns.findByUserIdAndExpiresAtAfter(eq("user-2"), any())).thenReturn(List.of());
        when(checkIns.countByCourtIdAndExpiresAtAfter(eq("court-1"), any())).thenReturn(1L);
        when(queue.findByCourtIdOrderByJoinedAtAsc("court-1")).thenReturn(List.of());

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.checkIn("court-1", "user-2"));

        assertEquals(409, error.getStatusCode().value());
        verify(checkIns, never()).save(any());
    }

    private static CourtHoursService openGymHours() {
        return new CourtHoursService() {
            @Override public boolean isOpen(Instant instant) { return true; }
            @Override public Instant closingAt(Instant instant) { return instant.plusSeconds(7_200); }
        };
    }
}
