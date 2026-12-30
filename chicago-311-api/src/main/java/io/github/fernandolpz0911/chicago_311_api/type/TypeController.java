package io.github.fernandolpz0911.chicago_311_api.type;

import java.util.List;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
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

    /**
     * The monthly series for every type, or for one type when {@code type} is given.
     *
     * @param type the exact service-request type to filter to, or null for all types
     */
    @GetMapping("/monthly")
    public List<TypeMonth> monthly(@RequestParam(required = false) String type) {
        return StringUtils.hasText(type) ? repository.monthly(type) : repository.monthly();
    }
}
