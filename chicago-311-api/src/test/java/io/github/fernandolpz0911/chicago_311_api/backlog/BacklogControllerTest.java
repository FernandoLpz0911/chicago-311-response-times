package io.github.fernandolpz0911.chicago_311_api.backlog;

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

@WebMvcTest(BacklogController.class)
class BacklogControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    BacklogRepository repository;

    @Test
    void returnsBacklogAsJson() throws Exception {
        when(repository.backlog()).thenReturn(List.of(
                new Backlog("Pothole", "4: 30-90 days", 120L),
                new Backlog("Pothole", "5: 90+ days", 45L)));

        mockMvc.perform(get("/api/backlog"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].type").value("Pothole"))
                .andExpect(jsonPath("$[0].ageBucket").value("4: 30-90 days"))
                .andExpect(jsonPath("$[0].openRequests").value(120))
                .andExpect(jsonPath("$[1].openRequests").value(45));
    }

    @Test
    void returnsEmptyArrayWhenNoData() throws Exception {
        when(repository.backlog()).thenReturn(List.of());

        mockMvc.perform(get("/api/backlog"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }
}
