package com.soporte.tickets;

import java.net.URI;
import java.util.List;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {
    private final TicketRepository repository;

    private final boolean allowWrites;

    public TicketController(TicketRepository repository,
                            @Value("${tickets.allow-writes:true}") boolean allowWrites) {
        this.repository = repository;
        this.allowWrites = allowWrites;
    }

    @GetMapping
    public List<Ticket> list() {
        return repository.findAll(Sort.by("id"));
    }

    @GetMapping("/{id}")
    public Ticket get(@PathVariable Long id) {
        return findTicket(id);
    }

    @PostMapping
    public ResponseEntity<Ticket> create(@Valid @RequestBody TicketRequest request) {
        checkWritesAllowed();
        Ticket saved = repository.save(new Ticket(request));
        return ResponseEntity.created(URI.create("/api/tickets/" + saved.getId())).body(saved);
    }

    @PutMapping("/{id}")
    public Ticket update(@PathVariable Long id, @Valid @RequestBody TicketRequest request) {
        checkWritesAllowed();
        Ticket ticket = findTicket(id);
        ticket.update(request);
        return repository.save(ticket);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        checkWritesAllowed();
        repository.delete(findTicket(id));
    }

    private void checkWritesAllowed() {
        if (!allowWrites) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    private Ticket findTicket(Long id) {
        return repository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
}
