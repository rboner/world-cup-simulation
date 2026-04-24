package com.wcsim;

import com.wcsim.match.RatingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class EndToEndTournamentTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private RatingService ratingService;

    @Test
    void fullTournamentFromResetToCompleteWithChampion() throws Exception {
        ratingService.recomputeAll();
        mockMvc.perform(post("/api/tournament/reset")).andExpect(status().isOk());

        for (int i = 0; i < 3; i++) {
            mockMvc.perform(post("/api/controls/sim-matchday")).andExpect(status().isOk());
        }
        mockMvc.perform(get("/api/tournament")).andExpect(jsonPath("$.stage").value("R32"));

        for (String expected : new String[]{"R16", "QF", "SF", "FINAL"}) {
            mockMvc.perform(post("/api/controls/sim-to-next-round")).andExpect(status().isOk());
            mockMvc.perform(get("/api/tournament")).andExpect(jsonPath("$.stage").value(expected));
        }

        mockMvc.perform(post("/api/controls/sim-to-next-round")).andExpect(status().isOk());
        mockMvc.perform(get("/api/tournament"))
                .andExpect(jsonPath("$.stage").value("COMPLETE"))
                .andExpect(jsonPath("$.championTeamId", notNullValue()));
    }
}
