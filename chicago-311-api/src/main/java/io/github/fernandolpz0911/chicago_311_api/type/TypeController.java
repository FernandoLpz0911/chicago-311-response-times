package io.github.fernandolpz0911.chicago_311_api.type;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 311 figures broken out by service-request type. */
@RestController
@RequestMapping("/api/types")
public class TypeController {

    private final TypeSummaryRepository repository;

    public TypeController(TypeSummaryRepository repository) {
        this.repository = repository;
    }

    /** Each request type with its volume and response-time percentiles, slowest first. */
    @GetMapping
    public List<TypeSummary> summary() {
        return repository.summary();
    }
}
