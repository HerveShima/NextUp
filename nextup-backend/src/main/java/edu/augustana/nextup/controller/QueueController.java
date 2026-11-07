package edu.augustana.nextup.controller;

import edu.augustana.nextup.dto.JoinQueueDto;
import edu.augustana.nextup.model.QueueEntry;
import edu.augustana.nextup.service.QueueService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class QueueController {
    private final QueueService queueService;

    public QueueController(QueueService queueService) {
        this.queueService = queueService;
    }

    @PostMapping("/courts/{courtId}/queue")
    public QueueEntry join(@PathVariable String courtId, @RequestBody(required = false) JoinQueueDto body,
                           Authentication authentication) {
        return queueService.join(courtId, body, (String) authentication.getPrincipal());
    }

    @GetMapping("/queue/me")
    public List<QueueEntry> mine(Authentication authentication) {
        return queueService.mine((String) authentication.getPrincipal());
    }

    @PostMapping("/queue/{queueEntryId}/confirm")
    public QueueEntry confirm(@PathVariable String queueEntryId, Authentication authentication) {
        return queueService.confirm(queueEntryId, (String) authentication.getPrincipal());
    }

    @PostMapping("/queue/{queueEntryId}/extend")
    public QueueEntry extend(@PathVariable String queueEntryId, Authentication authentication) {
        return queueService.extend(queueEntryId, (String) authentication.getPrincipal());
    }

    @PostMapping("/queue/{queueEntryId}/checkin")
    public QueueEntry checkIn(@PathVariable String queueEntryId, Authentication authentication) {
        return queueService.checkIn(queueEntryId, (String) authentication.getPrincipal());
    }

    @DeleteMapping("/queue/{queueEntryId}")
    public void leave(@PathVariable String queueEntryId, Authentication authentication) {
        queueService.leave(queueEntryId, (String) authentication.getPrincipal());
    }
}
