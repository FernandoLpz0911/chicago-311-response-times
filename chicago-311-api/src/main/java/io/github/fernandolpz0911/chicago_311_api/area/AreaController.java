package io.github.fernandolpz0911.chicago_311_api.area;

import java.util.List;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 311 figures by Chicago community area. */
@RestController
@RequestMapping("/api/areas")
public class AreaController {

    private final AreaRepository repository;

    public AreaController(AreaRepository repository) {
        this.repository = repository;
    }

    /**
     * Response time by community area for every type, or for one type when {@code type}
     * is given. Comparing areas within a single type is the meaningful view.
     *
     * @param type the exact service-request type to filter to, or null for all types
     */
    @GetMapping
    public List<AreaType> areas(@RequestParam(required = false) String type) {
        return StringUtils.hasText(type) ? repository.areas(type) : repository.areas();
    }

    /** One point per community area, for plotting on a map. */
    @GetMapping("/map")
    public List<AreaCentroid> map() {
        return repository.centroids();
    }
}
