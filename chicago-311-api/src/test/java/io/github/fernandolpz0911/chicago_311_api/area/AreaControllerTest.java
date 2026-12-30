package io.github.fernandolpz0911.chicago_311_api.area;

import static org.mockito.Mockito.verify;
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

@WebMvcTest(AreaController.class)
class AreaControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    AreaRepository repository;

    @Test
    void returnsAreasAsJson() throws Exception {
        when(repository.areas()).thenReturn(List.of(
                new AreaType(8, "Near North Side", "Pothole", 400L, 390L, 50.0, 220.0),
                new AreaType(28, "Near West Side", "Pothole", 350L, 340L, 44.0, 190.0)));

        mockMvc.perform(get("/api/areas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].communityArea").value(8))
                .andExpect(jsonPath("$[0].areaName").value("Near North Side"))
                .andExpect(jsonPath("$[0].type").value("Pothole"));
    }

    @Test
    void filtersToOneTypeWhenTypeGiven() throws Exception {
        when(repository.areas("Pothole")).thenReturn(List.of(
                new AreaType(8, "Near North Side", "Pothole", 400L, 390L, 50.0, 220.0)));

        mockMvc.perform(get("/api/areas").param("type", "Pothole"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        verify(repository).areas("Pothole");
    }

    @Test
    void keepsANullAreaNameForAnUnknownArea() throws Exception {
        when(repository.areas()).thenReturn(Arrays.asList(
                new AreaType(0, null, "Pothole", 5L, 0L, null, null)));

        mockMvc.perform(get("/api/areas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].areaName").value((Object) null))
                .andExpect(jsonPath("$[0].medianHours").value((Object) null));
    }

    @Test
    void returnsCentroidsForTheMap() throws Exception {
        when(repository.centroids()).thenReturn(List.of(
                new AreaCentroid(8, "Near North Side", 41.9, -87.63, 400L)));

        mockMvc.perform(get("/api/areas/map"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].latitude").value(41.9))
                .andExpect(jsonPath("$[0].longitude").value(-87.63))
                .andExpect(jsonPath("$[0].requests").value(400));
    }
}
