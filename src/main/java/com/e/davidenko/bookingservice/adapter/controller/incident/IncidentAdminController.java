package com.e.davidenko.bookingservice.adapter.controller.incident;

import com.e.davidenko.bookingservice.adapter.query.NotificationIncidents;
import com.e.davidenko.bookingservice.adapter.query.NotificationIncidents.Incident;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Profile("demo")
@Controller
@RequiredArgsConstructor
public class IncidentAdminController {
    private static final int PAGE_SIZE = 25;
    private static final String API = "/api/admin/incidents";
    private final NotificationIncidents incidents;

    public record IncidentPage(List<Incident> items, boolean hasNext) {}
    public record IncidentAction(OffsetDateTime incidentAt) {}

    @GetMapping("/admin/incidents")
    public String page() {
        return "incidents";
    }

    @GetMapping(API)
    @ResponseBody
    public IncidentPage incidents(@RequestParam(required = false) UUID bookingId,
                                  @RequestParam(defaultValue = "0") int page,
                                  @RequestParam(defaultValue = "false") boolean handled) {
        if (page < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }

        var rows = incidents.find(bookingId, handled, (long) page * PAGE_SIZE, PAGE_SIZE + 1);
        boolean hasNext = rows.size() > PAGE_SIZE;
        return new IncidentPage(hasNext ? rows.subList(0, PAGE_SIZE) : rows, hasNext);
    }

    @PostMapping(path = API + "/{id}/retry", consumes = "application/json")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void retry(@PathVariable UUID id, @RequestBody IncidentAction request) {
        if (!incidents.requeue(id, requireOccurrence(request))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
    }

    @PostMapping(path = API + "/{id}/handle", consumes = "application/json")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void handle(@PathVariable UUID id, @RequestBody IncidentAction request) {
        if (!incidents.markHandled(id, requireOccurrence(request))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
    }

    private static OffsetDateTime requireOccurrence(IncidentAction request) {
        if (request.incidentAt() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        return request.incidentAt();
    }
}
