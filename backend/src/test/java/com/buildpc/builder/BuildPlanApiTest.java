package com.buildpc.builder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import com.buildpc.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@Transactional
class BuildPlanApiTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    private PartFixture parts;
    private long smallDrive;

    @BeforeEach
    void setUp() {
        jdbc.update("update product set active = false");
        parts = new PartFixture(jdbc);
        parts.part("ram", "RAM", PartFixture.RAM, 5);
        parts.part("nguon-may-tinh", "PSU", PartFixture.PSU, 5);
        parts.part("vo-may-tinh", "Case", PartFixture.CASE, 5);
        smallDrive = drive("Small", 500, "SSD", 5);
    }

    @Test
    void a_visitor_gets_a_build_that_can_be_bought_as_it_is() throws Exception {
        var found = plans(6000000, 8, 240);
        assertThat(JsonPath.<List<Boolean>>read(found, "$.plans[*].check.purchasable")).containsExactly(true);
        assertThat(JsonPath.<Integer>read(found, "$.plans[0].check.total")).isEqualTo(6_000_000);
        assertThat(JsonPath.<List<Object>>read(found, "$.plans[0].check.results")).isEmpty();
    }

    @Test
    void a_budget_that_is_too_small_is_answered_with_the_lowest_price() throws Exception {
        var found = plans(5999999, 8, 240);
        assertThat(JsonPath.<List<Object>>read(found, "$.plans")).isEmpty();
        assertThat(JsonPath.<Integer>read(found, "$.lowestTotal")).isEqualTo(6_000_000);
    }

    @Test
    void wishes_for_memory_and_storage_are_kept() throws Exception {
        drive("Slow", 4000, "HDD", 5);
        drive("Gone", 2000, "SSD", 0);
        assertThat(plans(20_000_000, 8, 1000)).doesNotContain("lowestTotal");
        var big = drive("Big", 1000, "SSD", 5);
        var found = plans(20_000_000, 64, 1000);
        assertThat(JsonPath.<List<Integer>>read(found, "$.plans[0].check.items[?(@.slot == 'STORAGE')].variantId"))
                .containsExactly((int) big).doesNotContain((int) smallDrive);
        assertThat(JsonPath.<List<Integer>>read(found, "$.plans[0].check.items[?(@.slot == 'RAM')].quantity"))
                .containsExactly(2);
    }

    @Test
    void a_wrong_wish_is_refused() throws Exception {
        assertThat(recommend(0, 8, 240, "203.0.113.76").getStatus()).isEqualTo(400);
        assertThat(recommend(9_000_000, 0, 240, "203.0.113.76").getStatus()).isEqualTo(400);
    }

    @Test
    void one_address_cannot_keep_the_server_busy() throws Exception {
        var statuses = new ArrayList<Integer>();
        for (var i = 0; i < 31; i++) {
            statuses.add(recommend(1, 8, 240, "203.0.113.77").getStatus());
        }
        assertThat(statuses.subList(0, 30)).containsOnly(200);
        assertThat(statuses.getLast()).isEqualTo(429);
    }

    private long drive(String name, int gigabytes, String kind, int stock) {
        return parts.part("o-cung", name, "{\"interface\": \"M.2 NVMe\", \"capacity_gb\": %d, \"kind\": \"%s\"}"
                .formatted(gigabytes, kind), stock);
    }

    private String plans(long budget, int ramGb, int storageGb) throws Exception {
        var response = recommend(budget, ramGb, storageGb, "127.0.0.1");
        assertThat(response.getStatus()).as(response.getContentAsString(StandardCharsets.UTF_8)).isEqualTo(200);
        return response.getContentAsString(StandardCharsets.UTF_8);
    }

    private MockHttpServletResponse recommend(long budget, int ramGb, int storageGb, String address)
            throws Exception {
        return mvc.perform(post("/api/v1/builder/recommend").contentType(MediaType.APPLICATION_JSON).content("""
                {"purpose": "OFFICE", "budget": %d, "ramGb": %d, "storageGb": %d}"""
                .formatted(budget, ramGb, storageGb)).with(request -> {
                    request.setRemoteAddr(address);
                    return request;
                })).andReturn().getResponse();
    }
}
