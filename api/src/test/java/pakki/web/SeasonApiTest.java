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
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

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
            if (date.get("status").equals("PROMISED")) {
                assertThat((int) page.get("baleDay")).isLessThanOrEqualTo((int) page.get("liftDay"));
                assertThat((int) page.get("liftDay")).isLessThanOrEqualTo((int) page.get("clearByDay"));
                assertThat(page.get("earlyNo")).isNull();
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
