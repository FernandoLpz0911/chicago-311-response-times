package io.github.fernandolpz0911.chicago_311_api.channel;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ChannelController.class)
class ChannelControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    ChannelRepository repository;

    @Test
    void returnsChannelsAsJson() throws Exception {
        when(repository.channels()).thenReturn(List.of(
                new Channel("Phone Call", "Pothole", 2000L, 1900L, 60.0, 300.0),
                new Channel("Mobile App", "Pothole", 1500L, 1480L, 40.0, 180.0)));

        mockMvc.perform(get("/api/channels"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].origin").value("Phone Call"))
                .andExpect(jsonPath("$[0].type").value("Pothole"))
                .andExpect(jsonPath("$[1].medianHours").value(40.0));
    }

    @Test
    void filtersToOneTypeWhenTypeGiven() throws Exception {
        when(repository.channels("Pothole")).thenReturn(List.of(
                new Channel("Phone Call", "Pothole", 2000L, 1900L, 60.0, 300.0)));

        mockMvc.perform(get("/api/channels").param("type", "Pothole"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].origin").value("Phone Call"));

        verify(repository).channels("Pothole");
    }

    @Test
    void returnsEmptyArrayWhenNoData() throws Exception {
        when(repository.channels()).thenReturn(List.of());

        mockMvc.perform(get("/api/channels"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }
}
