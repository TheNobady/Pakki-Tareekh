package pakki.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest(properties = "SOLVER_SECONDS=1")
@AutoConfigureMockMvc
class DriverApiTest {

    @Autowired
    MockMvc mvc;

    private String season;
    private List<String> tokens;

    @BeforeEach
    void openASeasonWithDates() throws Exception {
        season = "/api/seasons/" + JsonPath.read(body(send("/api/seasons", "{\"level\":\"TIGHT\"}")), "$.id");
        send(season + "/plans", "{}").andExpect(status().isOk());
        tokens = JsonPath.read(body(send(season + "/dates", "{}")), "$.drivers[*].token");
    }

    @Test
    void thereIsOnePageForEachBalerAndOneForAllTrucks() throws Exception {
        assertThat(tokens).hasSize(4).doesNotHaveDuplicates().allMatch(token -> token.length() == 22);
        read(tokens.get(0)).andExpect(jsonPath("$.balerId").value("B1")).andExpect(jsonPath("$.currentDay").value(0));
        read(tokens.get(3)).andExpect(jsonPath("$.balerId").isEmpty());
        read("nobody").andExpect(status().isNotFound());
    }

    @Test
    void thePagesTogetherShowEveryJobOnce() throws Exception {
        int packed = 0;
        int lifted = 0;
        for (int day = 0; day <= 15; day++) {
            send(season + "/day", "{\"day\":%d}".formatted(day)).andExpect(status().isOk());
            for (String token : tokens.subList(0, 3)) {
                packed += JsonPath.<List<?>>read(body(read(token)), "$.today").size();
            }
            lifted += JsonPath.<List<?>>read(body(read(tokens.get(3))), "$.today").size();
        }
        assertThat(packed).isEqualTo(44);
        assertThat(lifted).isEqualTo(44);
        send(season + "/day", "{\"day\":3}").andExpect(status().isConflict());
        send(season + "/day", "{\"day\":16}").andExpect(status().isBadRequest());
    }

    @Test
    void liftedNeedsBaled() throws Exception {
        String trucks = tokens.get(3);
        String lot = null;
        String baler = null;
        for (int day = 0; day <= 15 && lot == null; day++) {
            send(season + "/day", "{\"day\":%d}".formatted(day));
            List<String> waiting = JsonPath.read(body(read(trucks)), "$.today[?(@.canDo == false)].lotId");
            for (String token : tokens.subList(0, 3)) {
                List<String> own = JsonPath.read(body(read(token)), "$.today[*].lotId");
                if (!waiting.isEmpty() && own.contains(waiting.get(0))) {
                    lot = waiting.get(0);
                    baler = token;
                }
            }
        }
        assertThat(lot).isNotNull();

        tap(trucks, lot, true).andExpect(status().isConflict());
        tap(baler, lot, true).andExpect(status().isOk());
        tap(trucks, lot, true).andExpect(status().isOk())
                .andExpect(jsonPath("$.today[?(@.lotId == '%s')].done".formatted(lot)).value(true));
        // A truck took it, so the baler can't take the tap back until the truck driver does.
        tap(baler, lot, false).andExpect(status().isConflict());
        tap(trucks, lot, false).andExpect(status().isOk());
        tap(baler, lot, false).andExpect(status().isOk())
                .andExpect(jsonPath("$.today[?(@.lotId == '%s')].done".formatted(lot)).value(false));
    }

    @Test
    void aBreakdownRepairsThePlanAndKeepsTheTap() throws Exception {
        send(season + "/day", "{\"day\":5}").andExpect(status().isOk());
        List<String> jobs = JsonPath.read(body(read(tokens.get(0))), "$.today[*].lotId");
        if (!jobs.isEmpty()) {
            tap(tokens.get(0), jobs.get(0), true).andExpect(status().isOk());
        }

        send("/api/driver/" + tokens.get(0) + "/breakdown", "{\"days\":4}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stop.fromDay").value(5))
                .andExpect(jsonPath("$.stop.days").value(4))
                .andExpect(jsonPath("$.tomorrow").isEmpty());
        // Only the finished job is left for today.
        read(tokens.get(0)).andExpect(jsonPath("$.today.length()").value(Math.min(1, jobs.size())));
        mvc.perform(get(season)).andExpect(jsonPath("$.stops[0].balerId").value("B1"))
                .andExpect(jsonPath("$.plans[3].kind").value("REPAIR"));

        send("/api/driver/" + tokens.get(0) + "/breakdown", "{\"days\":4}").andExpect(status().isConflict());
        send("/api/driver/" + tokens.get(1) + "/breakdown", "{\"days\":8}").andExpect(status().isBadRequest());
        send("/api/driver/" + tokens.get(3) + "/breakdown", "{\"days\":4}").andExpect(status().isBadRequest());
    }

    @Test
    void onlyTheJobsOfTodayCanBeTapped() throws Exception {
        List<String> tomorrow = JsonPath.read(body(read(tokens.get(3))), "$.tomorrow[*].lotId");
        for (String lot : tomorrow) {
            tap(tokens.get(3), lot, true).andExpect(status().isConflict());
        }
        tap(tokens.get(0), "L99", true).andExpect(status().isConflict());
        send("/api/driver/" + tokens.get(0) + "/taps", "{}").andExpect(status().isBadRequest());
    }

    private ResultActions tap(String token, String lotId, boolean done) throws Exception {
        return send("/api/driver/" + token + "/taps", "{\"lotId\":\"%s\",\"done\":%s}".formatted(lotId, done));
    }

    private ResultActions read(String token) throws Exception {
        return mvc.perform(get("/api/driver/" + token));
    }

    private ResultActions send(String path, String json) throws Exception {
        return mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private static String body(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString();
    }
}
