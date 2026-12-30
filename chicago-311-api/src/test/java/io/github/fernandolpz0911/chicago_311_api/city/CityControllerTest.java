package io.github.fernandolpz0911.chicago_311_api.city;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(CityController.class)
class CityControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    CityMonthRepository repository;

    @Test
    void returnsMonthlySeriesAsJson() throws Exception {
        when(repository.monthly()).thenReturn(List.of(
                new CityMonth(LocalDate.of(2024, 1, 1), 1000L, 800L, 12.5, 72.0),
                new CityMonth(LocalDate.of(2024, 2, 1), 1200L, 900L, 10.0, 60.0)));

        mockMvc.perform(get("/api/city/monthly"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].month").value("2024-01-01"))
                .andExpect(jsonPath("$[0].requests").value(1000))
                .andExpect(jsonPath("$[0].completed").value(800))
                .andExpect(jsonPath("$[0].medianHours").value(12.5))
                .andExpect(jsonPath("$[1].p90Hours").value(60.0));
    }

    @Test
    void returnsEmptyArrayWhenNoData() throws Exception {
        when(repository.monthly()).thenReturn(List.of());

        mockMvc.perform(get("/api/city/monthly"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }
}
