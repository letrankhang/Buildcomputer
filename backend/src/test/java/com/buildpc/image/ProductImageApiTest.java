package com.buildpc.image;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import javax.imageio.ImageIO;

import com.buildpc.IntegrationTest;
import com.buildpc.common.outbox.OutboxHandler;
import com.buildpc.common.outbox.OutboxMessage;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@Transactional
class ProductImageApiTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired List<OutboxHandler> handlers;

    private long product;

    @BeforeEach
    void setUp() {
        var mark = UUID.randomUUID().toString();
        product = jdbc.queryForObject("""
                with b as (insert into brand (name, slug, active) values ('B', ?, true) returning id)
                insert into product (category_id, brand_id, name, slug, description, warranty_months, warranty_policy,
                                     active, created_at, version)
                select (select id from category where slug = 'ram'), b.id, 'P', ?, '', 0, '', false, now(), 0 from b
                returning id
                """, Long.class, mark, mark);
    }

    @Test
    void images_are_made_smaller_flattened_and_public() throws Exception {
        var body = text(upload(picture("png", 2000, 1000)));
        var response = open(JsonPath.read(body, "$.url"));
        assertThat(response.getContentType()).isEqualTo("image/jpeg");
        assertThat(response.getHeader("Cache-Control")).contains("immutable").contains("public");
        var large = ImageIO.read(new ByteArrayInputStream(response.getContentAsByteArray()));
        assertThat(large.getWidth()).isEqualTo(1600);
        assertThat(large.getHeight()).isEqualTo(800);
        assertThat(new Color(large.getRGB(10, 10)).getRed()).as("transparent becomes white").isGreaterThan(250);
        var small = ImageIO.read(new ByteArrayInputStream(open(JsonPath.read(body, "$.smallUrl")).getContentAsByteArray()));
        assertThat(small.getWidth()).isEqualTo(400);
    }

    @Test
    void small_images_keep_their_size() throws Exception {
        var url = JsonPath.<String>read(text(upload(picture("jpg", 50, 30))), "$.url");
        assertThat(ImageIO.read(new ByteArrayInputStream(open(url).getContentAsByteArray())).getWidth()).isEqualTo(50);
    }

    @ParameterizedTest
    @ValueSource(strings = {"<svg xmlns='http://www.w3.org/2000/svg'/>", "GIF89a", "", "not an image"})
    void files_that_are_not_images_are_refused_whatever_their_name(String content) throws Exception {
        assertError(upload(content.getBytes(StandardCharsets.UTF_8)), 400, "NOT_AN_IMAGE");
    }

    @Test
    void broken_other_and_huge_images_are_refused() throws Exception {
        var whole = picture("png", 100, 100);
        assertError(upload(java.util.Arrays.copyOf(whole, 60)), 400, "NOT_AN_IMAGE");
        assertError(upload(picture("bmp", 10, 10)), 400, "NOT_AN_IMAGE");
        var huge = whole.clone();
        java.nio.ByteBuffer.wrap(huge).putInt(16, 50_000).putInt(20, 50_000);
        assertError(upload(huge), 400, "IMAGE_TOO_LARGE");
    }

    @Test
    void images_are_ordered_and_deleted_with_their_files() throws Exception {
        var first = text(upload(picture("jpg", 20, 20)));
        var second = text(upload(picture("jpg", 20, 20)));
        int a = JsonPath.read(first, "$.id");
        int b = JsonPath.read(second, "$.id");
        assertThat(order(b, a).getStatus()).isEqualTo(200);
        var shown = text(send(get("/api/v1/admin/products/" + product)));
        assertThat(JsonPath.<List<Integer>>read(shown, "$.images[*].id")).containsExactly(b, a);
        assertError(order(a), 409, "IMAGES_CHANGED");
        assertError(order(a, a), 409, "IMAGES_CHANGED");

        assertThat(send(delete("/api/v1/admin/images/" + a)).getStatus()).isEqualTo(204);
        assertThat(removals()).hasSize(1);
        assertThat(send(delete("/api/v1/admin/products/" + product)).getStatus()).isEqualTo(204);
        assertThat(removals()).hasSize(2);

        var handler = handlers.stream().filter(item -> item.eventType().equals("image.removed")).findFirst().orElseThrow();
        for (var payload : removals()) {
            handler.handle(new OutboxMessage(1, "image.removed", payload));
            handler.handle(new OutboxMessage(1, "image.removed", payload));
        }
        assertThat(mvc.perform(get(JsonPath.<String>read(first, "$.url"))).andReturn().getResponse().getStatus())
                .isEqualTo(404);
    }

    @Test
    void only_product_managers_may_change_images() throws Exception {
        var other = jwt().authorities(new SimpleGrantedAuthority("order:read"));
        var file = new MockMultipartFile("file", "a.jpg", "image/jpeg", picture("jpg", 5, 5));
        var path = "/api/v1/admin/products/" + product + "/images";
        assertThat(mvc.perform(multipart(path).file(file).with(other)).andReturn().getResponse().getStatus())
                .isEqualTo(403);
        assertThat(mvc.perform(put(path + "/order").with(other).contentType(MediaType.APPLICATION_JSON)
                .content("{\"ids\":[]}")).andReturn().getResponse().getStatus()).isEqualTo(403);
        assertThat(mvc.perform(delete("/api/v1/admin/images/1").with(other)).andReturn().getResponse().getStatus())
                .isEqualTo(403);
    }

    private static byte[] picture(String format, int width, int height) throws Exception {
        var type = format.equals("png") ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB;
        var output = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(width, height, type), format, output);
        return output.toByteArray();
    }

    private List<String> removals() {
        return jdbc.queryForList("select payload::text from outbox_event where event_type = 'image.removed'",
                String.class);
    }

    private MockHttpServletResponse upload(byte[] content) throws Exception {
        var file = new MockMultipartFile("file", "photo.jpg", "image/jpeg", content);
        return send(multipart("/api/v1/admin/products/" + product + "/images").file(file));
    }

    private MockHttpServletResponse order(Integer... ids) throws Exception {
        return send(put("/api/v1/admin/products/" + product + "/images/order")
                .contentType(MediaType.APPLICATION_JSON).content("{\"ids\":" + List.of(ids) + "}"));
    }

    private MockHttpServletResponse send(AbstractMockHttpServletRequestBuilder<?> request) throws Exception {
        return mvc.perform(request.with(jwt().authorities(new SimpleGrantedAuthority("product:write"))))
                .andReturn().getResponse();
    }

    private MockHttpServletResponse open(String url) throws Exception {
        var response = mvc.perform(get(url)).andReturn().getResponse();
        assertThat(response.getStatus()).isEqualTo(200);
        return response;
    }

    private static String text(MockHttpServletResponse response) throws Exception {
        assertThat(response.getStatus()).as(response.getContentAsString(StandardCharsets.UTF_8)).isBetween(200, 201);
        return response.getContentAsString(StandardCharsets.UTF_8);
    }

    private static void assertError(MockHttpServletResponse response, int status, String code) throws Exception {
        var body = response.getContentAsString(StandardCharsets.UTF_8);
        assertThat(response.getStatus()).as(body).isEqualTo(status);
        assertThat(JsonPath.<String>read(body, "$.code")).isEqualTo(code);
    }
}
