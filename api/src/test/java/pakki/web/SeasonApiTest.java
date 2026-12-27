package pakki.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest(properties = "SOLVER_SECONDS=1")
@AutoConfigureMockMvc
class SeasonApiTest {

    @Autowired
    MockMvc mvc;

    @Test
    void aNewSeasonCanBeReadBack() throws Exception {
        String created = create("FEW");
        String id = JsonPath.read(created, "$.id");

        String read = mvc.perform(get("/api/seasons/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("DRAFT"))
                .andExpect(jsonPath("$.data.level").value("FEW"))
                .andExpect(jsonPath("$.data.lots.length()").value(44))
                .andExpect(jsonPath("$.data.balers.length()").value(2))
                .andReturn().getResponse().getContentAsString();
        assertThat(read).isEqualTo(created);
    }

    @Test
    void twoVisitorsGetTheSameDataInSeparateSeasons() throws Exception {
        String first = create("FEW");
        String second = create("FEW");

        assertThat((Object) JsonPath.read(first, "$.data")).isEqualTo(JsonPath.read(second, "$.data"));
        assertThat((String) JsonPath.read(first, "$.id")).isNotEqualTo(JsonPath.read(second, "$.id"));
    }

    @Test
    void makingThePlansReturnsAllThreeAndKeepsThem() throws Exception {
        String id = JsonPath.read(create("FEW"), "$.id");

        String planned = mvc.perform(post("/api/seasons/" + id + "/plans"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("PLANNED"))
                .andExpect(jsonPath("$.plans[*].kind").value(contains("PHONE", "URGENT", "OURS")))
                .andExpect(jsonPath("$.plans[2].lots.length()").value(44))
                .andExpect(jsonPath("$.plans[2].strawLeftTonnes").isNumber())
                .andReturn().getResponse().getContentAsString();

        String read = mvc.perform(get("/api/seasons/" + id)).andReturn().getResponse().getContentAsString();
        assertThat(read).isEqualTo(planned);

        mvc.perform(post("/api/seasons/" + id + "/plans"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("WRONG_STATE"));
    }

    @Test
    void givingTheDatesTellsEveryFarmer() throws Exception {
        String id = JsonPath.read(create("FEW"), "$.id");
        mvc.perform(post("/api/seasons/" + id + "/dates"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("WRONG_STATE"));

        mvc.perform(post("/api/seasons/" + id + "/plans")).andExpect(status().isOk());
        String issued = mvc.perform(post("/api/seasons/" + id + "/dates"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("ISSUED"))
                .andExpect(jsonPath("$.dates.length()").value(44))
                .andExpect(jsonPath("$.dates[0].dayCounts.length()").value(16))
                .andExpect(jsonPath("$.badDays.seasons").value(2000))
                .andReturn().getResponse().getContentAsString();

        List<Map<String, Object>> dates = JsonPath.read(issued, "$.dates");
        assertThat(dates).extracting(date -> date.get("token")).doesNotHaveDuplicates();
        for (Map<String, Object> date : dates) {
            String farmer = mvc.perform(get("/api/farmer/" + date.get("token")))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();
            Map<String, Object> page = JsonPath.read(farmer, "$");
            assertThat(page.get("lotId")).isEqualTo(date.get("lotId"));
            assertThat(page.get("status")).isEqualTo(date.get("status"));
            assertThat(page.get("clearByDay")).isEqualTo(date.get("clearByDay"));
            assertThat(page.get("pakki")).isEqualTo(date.get("pakki"));
            assertThat(page.get("percent")).isEqualTo(date.get("percent"));
            if (date.get("status").equals("PROMISED")) {
                assertThat((int) page.get("baleDay")).isLessThanOrEqualTo((int) page.get("liftDay"));
                assertThat((int) page.get("liftDay")).isLessThanOrEqualTo((int) page.get("clearByDay"));
                assertThat(page.get("earlyNo")).isNull();
                assertThat((boolean) page.get("pakki")).isEqualTo((int) page.get("percent") >= 90);
            } else {
                assertThat(page.get("liftDay")).isNull();
                assertThat(page.get("earlyNo")).isNotNull();
            }
        }

        mvc.perform(post("/api/seasons/" + id + "/dates"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("WRONG_STATE"));
    }

    @Test
    void stoppingABalerRepairsThePlanAndUpdatesTheFarmers() throws Exception {
        String id = JsonPath.read(create("TIGHT"), "$.id");
        stop(id, "B1", 5, 4).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("WRONG_STATE"));
        mvc.perform(post("/api/seasons/" + id + "/plans")).andExpect(status().isOk());
        mvc.perform(post("/api/seasons/" + id + "/dates")).andExpect(status().isOk());

        String repaired = stop(id, "B1", 5, 4)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("ISSUED"))
                .andExpect(jsonPath("$.plans[*].kind").value(contains("PHONE", "URGENT", "OURS", "REPAIR")))
                .andExpect(jsonPath("$.stops[0].balerId").value("B1"))
                .andExpect(jsonPath("$.todayPlan.kind").value("PHONE"))
                .andExpect(jsonPath("$.dates[0].oldClearByDay").isNumber())
                .andReturn().getResponse().getContentAsString();

        // The farmer's page follows the repaired plan.
        Integer newLiftDay = JsonPath.read(repaired, "$.plans[3].lots[0].liftDay");
        String token = JsonPath.read(repaired, "$.dates[0].token");
        mvc.perform(get("/api/farmer/" + token)).andExpect(jsonPath("$.liftDay").value(newLiftDay));

        stop(id, "B1", 9, 1).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("WRONG_STATE"));
        stop(id, "B2", 6, 2)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.plans.length()").value(4))
                .andExpect(jsonPath("$.stops.length()").value(2));
        stop(id, "B9", 5, 4).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @CsvSource({"B1,0,4", "B1,15,1", "B1,5,0", "B1,5,8", "B1,,4", "B1,5,", ",5,4"})
    void aStopOutsideTheSeasonIsRejected(String balerId, Integer fromDay, Integer days) throws Exception {
        String id = JsonPath.read(create("FEW"), "$.id");
        stop(id, balerId, fromDay, days)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    private ResultActions stop(String id, String balerId, Integer fromDay, Integer days) throws Exception {
        String baler = balerId == null ? "null" : "\"" + balerId + "\"";
        return mvc.perform(post("/api/seasons/" + id + "/stops")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"balerId\":%s,\"fromDay\":%s,\"days\":%s}".formatted(baler, fromDay, days)));
    }

    @Test
    void aMissingSeasonCannotBePlanned() throws Exception {
        mvc.perform(post("/api/seasons/00000000-0000-0000-0000-000000000000/plans"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"level\":\"HUGE\"}", "{}", "not json", ""})
    void badInputIsRejected(String body) throws Exception {
        mvc.perform(post("/api/seasons").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.detail").isNotEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/seasons/00000000-0000-0000-0000-000000000000", "/api/seasons/abc", "/api/farmer/abc", "/api/nothing"})
    void missingThingsAreNotFound(String path) throws Exception {
        mvc.perform(get(path))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"))
                .andExpect(jsonPath("$.detail").isNotEmpty());
    }

    private String create(String level) throws Exception {
        return mvc.perform(post("/api/seasons")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"level\":\"" + level + "\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
    }
}
