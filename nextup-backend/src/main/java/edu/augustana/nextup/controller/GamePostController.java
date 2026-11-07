package edu.augustana.nextup.controller;

import edu.augustana.nextup.dto.CreateGamePostDto;
import edu.augustana.nextup.dto.GamePostDetailDto;
import edu.augustana.nextup.dto.GamePostSummaryDto;
import edu.augustana.nextup.model.GamePost;
import edu.augustana.nextup.service.GamePostService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/games")
public class GamePostController {
    private final GamePostService gamePostService;

    public GamePostController(GamePostService gamePostService) {
        this.gamePostService = gamePostService;
    }

    @GetMapping
    public List<GamePostSummaryDto> list(@RequestParam(required = false) String sport,
                                         @RequestParam(required = false) String comfortLevel,
                                         @RequestParam(required = false) String courtId) {
        return gamePostService.list(sport, comfortLevel, courtId);
    }

    @GetMapping("/cancellations")
    public List<GamePostSummaryDto> cancellations(Authentication authentication) {
        return gamePostService.cancellationsFor((String) authentication.getPrincipal());
    }

    @GetMapping("/{gameId}")
    public GamePostDetailDto get(@PathVariable String gameId) {
        return gamePostService.get(gameId);
    }

    @PostMapping
    public GamePost create(@Valid @RequestBody CreateGamePostDto body, Authentication authentication) {
        return gamePostService.create(body, (String) authentication.getPrincipal());
    }

    @PostMapping("/{gameId}/join")
    public GamePost join(@PathVariable String gameId, Authentication authentication) {
        return gamePostService.join(gameId, (String) authentication.getPrincipal());
    }

    @PostMapping("/{gameId}/leave")
    public GamePost leave(@PathVariable String gameId, Authentication authentication) {
        return gamePostService.leave(gameId, (String) authentication.getPrincipal());
    }

    @DeleteMapping("/{gameId}")
    public void delete(@PathVariable String gameId, Authentication authentication) {
        gamePostService.delete(gameId, (String) authentication.getPrincipal());
    }
}
