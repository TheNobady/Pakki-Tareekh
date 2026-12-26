package pakki.web;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class HealthAndPagesTest {

    @Autowired
    MockMvc mvc;

    @Test
    void healthSolvesTheTinyModel() throws Exception {
        mvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.solver").value("OPTIMAL"));
    }

    @Test
    void pagePathWithoutAFileReturnsIndexHtml() throws Exception {
        mvc.perform(get("/season/123"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Test page")));
    }

    @Test
    void unknownApiPathIsNotFound() throws Exception {
        mvc.perform(get("/api/nothing")).andExpect(status().isNotFound());
    }
}
