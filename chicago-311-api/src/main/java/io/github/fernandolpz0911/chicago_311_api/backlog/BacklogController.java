package io.github.fernandolpz0911.chicago_311_api.backlog;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Requests still open, grouped by type and how long they have waited. */
@RestController
@RequestMapping("/api/backlog")
public class BacklogController {

    private final BacklogRepository repository;

    public BacklogController(BacklogRepository repository) {
        this.repository = repository;
    }

    /** Open requests by type and age bucket. */
    @GetMapping
    public List<Backlog> backlog() {
        return repository.backlog();
    }
}
