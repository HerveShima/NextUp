package edu.augustana.nextup.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Map;

@Service
public class CourtHoursService {
    public static final ZoneId ZONE = ZoneId.of("America/Chicago");
    private static final DateTimeFormatter DISPLAY = DateTimeFormatter.ofPattern("h:mm a");
    private static final Map<DayOfWeek, LocalTime[]> HOURS = Map.of(
            DayOfWeek.SUNDAY, times("10:00", "22:00"),
            DayOfWeek.MONDAY, times("07:00", "22:00"),
            DayOfWeek.TUESDAY, times("07:00", "22:00"),
            DayOfWeek.WEDNESDAY, times("07:00", "22:00"),
            DayOfWeek.THURSDAY, times("07:00", "22:00"),
            DayOfWeek.FRIDAY, times("07:00", "20:00"),
            DayOfWeek.SATURDAY, times("09:00", "18:00"));

    public boolean isOpen(Instant instant) {
        ZonedDateTime local = instant.atZone(ZONE);
        LocalTime[] hours = HOURS.get(local.getDayOfWeek());
        LocalTime time = local.toLocalTime();
        return !time.isBefore(hours[0]) && time.isBefore(hours[1]);
    }

    public Instant closingAt(Instant instant) {
        ZonedDateTime local = instant.atZone(ZONE);
        return local.toLocalDate().atTime(HOURS.get(local.getDayOfWeek())[1]).atZone(ZONE).toInstant();
    }

    public void requireGameWithinHours(Instant start, Instant end) {
        ZonedDateTime localStart = start.atZone(ZONE);
        ZonedDateTime localEnd = end.atZone(ZONE);
        LocalTime[] hours = HOURS.get(localStart.getDayOfWeek());
        if (!localStart.toLocalDate().equals(localEnd.toLocalDate())
                || localStart.toLocalTime().isBefore(hours[0])
                || localEnd.toLocalTime().isAfter(hours[1])) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Choose a game time within PepsiCo Rec Gym hours: " + hoursText(localStart.getDayOfWeek()) + ".");
        }
    }

    public String todayHours(Instant instant) {
        return hoursText(instant.atZone(ZONE).getDayOfWeek());
    }

    public String weeklyHours() {
        return "Sun 10 AM–10 PM · Mon–Thu 7 AM–10 PM · Fri 7 AM–8 PM · Sat 9 AM–6 PM";
    }

    private static String hoursText(DayOfWeek day) {
        LocalTime[] hours = HOURS.get(day);
        return DISPLAY.format(hours[0]) + "–" + DISPLAY.format(hours[1]);
    }

    private static LocalTime[] times(String open, String close) {
        return new LocalTime[]{LocalTime.parse(open), LocalTime.parse(close)};
    }
}
