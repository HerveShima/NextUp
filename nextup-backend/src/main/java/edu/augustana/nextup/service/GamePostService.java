package edu.augustana.nextup.service;

import edu.augustana.nextup.dto.CreateGamePostDto;
import edu.augustana.nextup.dto.GameParticipantDto;
import edu.augustana.nextup.dto.GamePostDetailDto;
import edu.augustana.nextup.dto.GamePostSummaryDto;
import edu.augustana.nextup.model.GamePost;
import edu.augustana.nextup.model.Court;
import edu.augustana.nextup.model.SportPreference;
import edu.augustana.nextup.model.User;
import edu.augustana.nextup.repository.CourtRepository;
import edu.augustana.nextup.repository.CheckInRepository;
import edu.augustana.nextup.repository.GamePostRepository;
import edu.augustana.nextup.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class GamePostService {
    private final GamePostRepository gamePostRepository;
    private final UserRepository userRepository;
    private final CourtRepository courtRepository;
    private final CourtReservationService courtReservationService;
    private final CheckInRepository checkInRepository;
    private final CourtHoursService courtHoursService;

    public GamePostService(GamePostRepository gamePostRepository, UserRepository userRepository,
                           CourtRepository courtRepository, CourtReservationService courtReservationService,
                           CheckInRepository checkInRepository, CourtHoursService courtHoursService) {
        this.gamePostRepository = gamePostRepository;
        this.userRepository = userRepository;
        this.courtRepository = courtRepository;
        this.courtReservationService = courtReservationService;
        this.checkInRepository = checkInRepository;
        this.courtHoursService = courtHoursService;
    }

    public List<GamePostSummaryDto> list(String sport, String comfortLevel, String courtId) {
        Instant now = Instant.now();
        return gamePostRepository.findUpcomingOrLive(now).stream()
                .filter(GamePostService::isOpen)
                .filter(post -> matches(post.getSport(), sport))
                .filter(post -> matches(post.getComfortLevel(), comfortLevel))
                .filter(post -> courtId == null || courtId.isBlank() || courtId.equals(post.getCourtId()))
                .map(GamePostSummaryDto::from)
                .collect(Collectors.toList());
    }

    public List<GamePostSummaryDto> cancellationsFor(String userId) {
        return gamePostRepository.findByParticipantIdsContainingAndStatusOrderByCancelledAtDesc(userId, "cancelled")
                .stream().filter(post -> !Objects.equals(post.getCreatorId(), userId))
                .map(GamePostSummaryDto::from).toList();
    }

    public GamePostDetailDto get(String id) {
        GamePost post = findPost(id);
        List<GameParticipantDto> participants = new ArrayList<>();
        for (String userId : post.getParticipantIds()) {
            userRepository.findById(userId).ifPresent(user -> participants.add(new GameParticipantDto(
                    user.getId(), user.getDisplayName(), comfortFor(user, post.getSport()))));
        }
        return GamePostDetailDto.from(post, participants);
    }

    @Transactional
    public GamePost create(CreateGamePostDto body, String userId) {
        lockUser(userId);
        Court court = courtRepository.findById(body.getCourtId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Court not found."));
        if (court.getSportType() == null || !court.getSportType().equalsIgnoreCase(body.getSport())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "This court is listed for " + court.getSportType() + ". Choose a court for the sport you want to play.");
        }
        courtRepository.save(court);
        int durationMinutes = body.getDurationMinutes() == null ? 90 : body.getDurationMinutes();
        Instant endTime = body.getStartTime().plus(Duration.ofMinutes(durationMinutes));
        courtHoursService.requireGameWithinHours(body.getStartTime(), endTime);
        String format = body.getPlayFormat() == null ? "full_court" : body.getPlayFormat().toLowerCase(Locale.ROOT);
        if (!"full_court".equals(format) && !"half_court".equals(format)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose full court or half court.");
        }
        if ("half_court".equals(format) && !"basketball".equalsIgnoreCase(body.getSport())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Half-court games are available for basketball only.");
        }
        int maxPlayers = "half_court".equals(format) ? 6 : 10;
        if (body.getPlayersNeeded() < 2 || body.getPlayersNeeded() > maxPlayers) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Choose between 2 and " + maxPlayers + " players for this court format.");
        }
        String area = "full";
        if ("half_court".equals(format)) {
            area = courtReservationService.availableHalf(body.getCourtId(), body.getStartTime(), endTime)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
                            "Both halves of this court are reserved during that time. Choose another time or court."));
        }
        if (checkInRepository.countByCourtIdAndExpiresAtAfter(body.getCourtId(), body.getStartTime()) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This court has active check-ins that overlap the game time. Choose another court or time.");
        }
        courtReservationService.conflict(body.getCourtId(), body.getStartTime(), endTime, area, null)
                .ifPresent(block -> { throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "This court is already reserved during that time. Choose another court or time."); });
        ensureNoOverlap(userId, body.getStartTime(), endTime, null);
        GamePost post = new GamePost();
        post.setCreatorId(userId);
        post.setCourtId(body.getCourtId());
        post.setSport(body.getSport());
        post.setPlayFormat(format);
        post.setCourtArea(area);
        post.setStartTime(body.getStartTime());
        post.setDurationMinutes(durationMinutes);
        post.setEndTime(endTime);
        post.setPlayersNeeded(body.getPlayersNeeded());
        post.setComfortLevel(body.getComfortLevel());
        post.setBeginnerFriendly(body.isBeginnerFriendly());
        post.setNote(body.getNote());
        post.setParticipantIds(new ArrayList<>(List.of(userId)));
        post.setCreatedAt(Instant.now());
        return gamePostRepository.save(post);
    }

    @Transactional
    public GamePost join(String id, String userId) {
        lockUser(userId);
        GamePost post = findPost(id);
        if (!isOpen(post)) throw new ResponseStatusException(HttpStatus.CONFLICT, "This game was cancelled.");
        if (!effectiveEnd(post).isAfter(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This game has ended.");
        }
        if (post.getParticipantIds().contains(userId)) return post;
        ensureNoOverlap(userId, post.getStartTime(), effectiveEnd(post), id);
        if (post.getParticipantIds().size() >= post.getPlayersNeeded()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This game is full.");
        }
        post.getParticipantIds().add(userId);
        return gamePostRepository.save(post);
    }

    @Transactional
    public GamePost leave(String id, String userId) {
        lockUser(userId);
        GamePost post = findPost(id);
        if (!isOpen(post)) throw new ResponseStatusException(HttpStatus.CONFLICT, "This game has already been cancelled.");
        post.getParticipantIds().remove(userId);
        return gamePostRepository.save(post);
    }

    @Transactional
    public void delete(String id, String userId) {
        lockUser(userId);
        GamePost post = findPost(id);
        if (!Objects.equals(post.getCreatorId(), userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the creator can delete this game.");
        }
        if (!isOpen(post)) return;
        if (post.getStartTime() != null && !post.getStartTime().isAfter(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This game has already started. It can’t be cancelled now.");
        }
        post.setStatus("cancelled");
        post.setCancelledAt(Instant.now());
        gamePostRepository.save(post);
    }

    private void lockUser(String userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found."));
        userRepository.save(user);
    }

    private void ensureNoOverlap(String userId, Instant start, Instant end, String ignoredGameId) {
        for (GamePost existing : gamePostRepository.findByParticipantIdsContainingOrderByStartTimeAsc(userId)) {
            if (Objects.equals(existing.getId(), ignoredGameId) || !isOpen(existing) || existing.getStartTime() == null) continue;
            if (start.isBefore(effectiveEnd(existing)) && existing.getStartTime().isBefore(end)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "This overlaps another game you joined. Leave that game or choose another time.");
            }
        }
    }

    private static Instant effectiveEnd(GamePost post) {
        if (post.getEndTime() != null) return post.getEndTime();
        int minutes = post.getDurationMinutes() == null ? 90 : post.getDurationMinutes();
        return post.getStartTime().plus(Duration.ofMinutes(minutes));
    }

    private static boolean isOpen(GamePost post) {
        return post.getStatus() == null || "open".equals(post.getStatus());
    }

    private GamePost findPost(String id) {
        return gamePostRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Game not found."));
    }

    private static boolean matches(String value, String filter) {
        return filter == null || filter.isBlank() || (value != null && value.equalsIgnoreCase(filter));
    }

    private static String comfortFor(User user, String sport) {
        if (user.getSports() == null) return null;
        return user.getSports().stream()
                .filter(preference -> preference.getSport() != null && preference.getSport().equalsIgnoreCase(sport))
                .map(SportPreference::getComfortLevel)
                .findFirst().orElse(null);
    }
}
