package io.github.fernandolpz0911.chicago_311_api.city;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Citywide 311 figures. */
@RestController
@RequestMapping("/api/city")
public class CityController {

    private final CityMonthRepository repository;

    public CityController(CityMonthRepository repository) {
        this.repository = repository;
    }

    /** Monthly request volume and response-time percentiles across the whole city. */
    @GetMapping("/monthly")
    public List<CityMonth> monthly() {
        return repository.monthly();
    }
}
