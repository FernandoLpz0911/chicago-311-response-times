package io.github.fernandolpz0911.chicago_311_api.type;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(TypeController.class)
class TypeControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    TypeSummaryRepository repository;

    @Test
    void returnsTypeSummaryAsJson() throws Exception {
        when(repository.summary()).thenReturn(List.of(
                new TypeSummary("Pothole", 5000L, 4800L, 48.0, 240.0),
                new TypeSummary("Graffiti Removal", 3000L, 2950L, 12.0, 36.0)));

        mockMvc.perform(get("/api/types"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].type").value("Pothole"))
                .andExpect(jsonPath("$[0].requests").value(5000))
                .andExpect(jsonPath("$[0].completed").value(4800))
                .andExpect(jsonPath("$[0].medianHours").value(48.0))
                .andExpect(jsonPath("$[1].p90Hours").value(36.0));
    }

    @Test
    void keepsANullMedianForATypeWithNoCompletedRequests() throws Exception {
        when(repository.summary()).thenReturn(Arrays.asList(
                new TypeSummary("Sign Repair", 40L, 0L, null, null)));

        mockMvc.perform(get("/api/types"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].completed").value(0))
                .andExpect(jsonPath("$[0].medianHours").value((Object) null));
    }

    @Test
    void returnsEmptyArrayWhenNoData() throws Exception {
        when(repository.summary()).thenReturn(List.of());

        mockMvc.perform(get("/api/types"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }
}
