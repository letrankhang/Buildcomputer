package com.buildpc.builder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;

import com.buildpc.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@Transactional
class BuilderApiTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    private PartFixture parts;

    @BeforeEach
    void setUp() {
        parts = new PartFixture(jdbc);
    }

    @Test
    void a_complete_build_gets_its_price_and_power_in_under_a_second() throws Exception {
        var items = parts.completeBuild();
        check(items);
        var start = System.nanoTime();
        var body = text(check(items));
        assertThat(Duration.ofNanos(System.nanoTime() - start)).isLessThan(Duration.ofSeconds(1));
        assertThat(JsonPath.<Boolean>read(body, "$.purchasable")).as(body).isTrue();
        assertThat(JsonPath.<Integer>read(body, "$.total")).isEqualTo(8_000_000);
        assertThat(JsonPath.<Integer>read(body, "$.estimatedWatt")).isEqualTo(405);
        assertThat(JsonPath.<Integer>read(body, "$.recommendedPsuWatt")).isEqualTo(550);
        assertThat(JsonPath.<List<String>>read(body, "$.items[*].slot")).containsExactly("CPU", "MAINBOARD", "RAM",
                "GPU", "STORAGE", "PSU", "CASE");
    }

    @Test
    void a_wrong_socket_keeps_both_parts_and_names_both_sockets() throws Exception {
        var intel = parts.part("mainboard", "BoardIntel", PartFixture.BOARD.formatted("LGA1851"), 5);
        var body = text(check(List.of("CPU:%d:1".formatted(parts.cpu), "MAINBOARD:%d:1".formatted(intel))));
        assertThat(JsonPath.<Boolean>read(body, "$.purchasable")).isFalse();
        assertThat(JsonPath.<List<String>>read(body, "$.results[?(@.rule == 'TT-01')].message"))
                .containsExactly("CPU dùng socket AM5, Mainboard dùng LGA1851");
        assertThat(JsonPath.<List<String>>read(body, "$.items[*].slot")).hasSize(2);
        assertThat(JsonPath.<List<String>>read(body, "$.missingSlots")).containsExactly("RAM", "STORAGE", "PSU",
                "CASE");
    }

    @Test
    void only_fitting_parts_are_offered_unless_the_customer_asks_for_all() throws Exception {
        parts.part("mainboard", "BoardIntel", PartFixture.BOARD.formatted("LGA1851"), 5);
        var selected = "&selected=CPU:%d:1".formatted(parts.cpu);
        assertThat(names(options("MAINBOARD", selected))).containsExactly("BoardAM5 " + parts.mark);
        var all = options("MAINBOARD", selected + "&all=true");
        assertThat(names(all)).containsExactlyInAnyOrder("BoardAM5 " + parts.mark, "BoardIntel " + parts.mark);
        assertThat(JsonPath.<List<String>>read(all, "$.items[?(@.fits == false)].results[0].rule"))
                .containsExactly("TT-01");
    }

    @Test
    void the_first_part_can_be_chosen_without_any_other() throws Exception {
        assertThat(names(options("MAINBOARD", "&all=false&page=0"))).containsExactly("BoardAM5 " + parts.mark);
    }

    @Test
    void a_cpu_without_graphics_is_offered_and_parts_in_stock_come_first() throws Exception {
        parts.part("cpu", "CPU-F", PartFixture.CPU.formatted(false), 0);
        assertThat(names(options("CPU", "&selected=MAINBOARD:%d:1".formatted(parts.board))))
                .containsExactly("CPU " + parts.mark, "CPU-F " + parts.mark);
    }

    @ParameterizedTest
    @CsvSource({"RAM:%d:1", "CPU:%d:2", "CPU:999999999:1", "CPU:%d:9"})
    void impossible_builds_are_refused(String item) throws Exception {
        assertThat(check(List.of(item.formatted(parts.cpu))).getStatus()).isEqualTo(400);
        assertThat(mvc.perform(get("/api/v1/builder/parts?slot=RAM&selected=" + item.formatted(parts.cpu))).andReturn()
                .getResponse().getStatus()).isEqualTo(400);
    }

    private MockHttpServletResponse check(List<String> items) throws Exception {
        return mvc.perform(post("/api/v1/builder/check").contentType(MediaType.APPLICATION_JSON)
                .content("{\"items\": " + PartFixture.json(items) + "}")).andReturn().getResponse();
    }

    private String options(String slot, String more) throws Exception {
        return text(mvc.perform(get("/api/v1/builder/parts?slot=" + slot + "&q=" + parts.mark + more)).andReturn()
                .getResponse());
    }

    private static List<String> names(String body) {
        return JsonPath.read(body, "$.items[*].name");
    }

    private static String text(MockHttpServletResponse response) throws Exception {
        assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(200);
        return response.getContentAsString(StandardCharsets.UTF_8);
    }
}
