package io.github.fernandolpz0911.chicago_311_api.channel;

import java.util.List;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Response time by how a request came in (phone, web, app). */
@RestController
@RequestMapping("/api/channels")
public class ChannelController {

    private final ChannelRepository repository;

    public ChannelController(ChannelRepository repository) {
        this.repository = repository;
    }

    /**
     * Channel figures for every type, or for one type when {@code type} is given.
     *
     * @param type the exact service-request type to filter to, or null for all types
     */
    @GetMapping
    public List<Channel> channels(@RequestParam(required = false) String type) {
        return StringUtils.hasText(type) ? repository.channels(type) : repository.channels();
    }
}
