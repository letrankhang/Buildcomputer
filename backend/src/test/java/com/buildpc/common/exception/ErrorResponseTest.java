package com.buildpc.common.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@WebMvcTest(controllers = ErrorResponseTest.ProbeController.class)
@Import({ErrorResponseTest.ProbeController.class, ErrorResponseTest.OpenAccess.class})
class ErrorResponseTest {

    record ProbeRequest(@NotBlank String name) {
    }

    record ProbeFilter(Integer page, @NotBlank String sort) {
    }

    static class OutOfProbesException extends ApiException {
        OutOfProbesException() {
            super(HttpStatus.UNPROCESSABLE_ENTITY, "OUT_OF_PROBES", "Hết lượt", "Chỉ còn 0 lượt");
        }
    }

    /** This test is about error bodies; access rules are tested with the real configuration. */
    @TestConfiguration(proxyBeanMethods = false)
    static class OpenAccess {
        @Bean
        SecurityFilterChain openAccess(HttpSecurity http) throws Exception {
            return http.csrf(AbstractHttpConfigurer::disable).build();
        }
    }

    // Nested in a test class so component scanning never picks it up elsewhere.
    @RestController
    static class ProbeController {
        @PostMapping("/probe")
        void create(@Valid @RequestBody ProbeRequest request) {
        }

        @GetMapping("/probe")
        void read(@RequestParam Long id) {
            throw new NotFoundException("sản phẩm", id);
        }

        @GetMapping("/probe/search")
        void search(@Valid ProbeFilter filter) {
        }

        @GetMapping("/probe/business")
        void business() {
            throw new OutOfProbesException();
        }

        @GetMapping("/probe/conflict")
        void conflict() {
            throw new ObjectOptimisticLockingFailureException("Product", 1L);
        }

        @GetMapping("/probe/boom")
        void boom() {
            throw new IllegalStateException("secret-db-detail");
        }
    }

    @Autowired MockMvc mvc;

    @Test
    void invalid_body_returns_400_with_field_errors() throws Exception {
        mvc.perform(post("/probe").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.title").isNotEmpty())
                .andExpect(jsonPath("$.detail").isNotEmpty())
                .andExpect(jsonPath("$.errors", hasSize(1)))
                .andExpect(jsonPath("$.errors[0].field").value("name"))
                .andExpect(jsonPath("$.errors[0].message").value("Không được để trống"));
    }

    @Test
    void broken_json_returns_400_malformed() throws Exception {
        mvc.perform(post("/probe").contentType(MediaType.APPLICATION_JSON).content("{\"name\":"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"))
                .andExpect(jsonPath("$.errors", hasSize(0)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/probe?id=abc", "/probe"})
    void wrong_or_missing_param_returns_400_malformed(String url) throws Exception {
        mvc.perform(get(url))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    @Test
    void wrong_type_in_query_object_returns_400_malformed_without_internals() throws Exception {
        mvc.perform(get("/probe/search?page=abc&sort=price"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"))
                .andExpect(jsonPath("$.errors", hasSize(1)))
                .andExpect(jsonPath("$.errors[0].field").value("page"))
                .andExpect(jsonPath("$.errors[0].message").value("Sai kiểu dữ liệu"))
                .andExpect(content().string(not(containsString("java.lang"))));
    }

    @Test
    void unknown_path_returns_404() throws Exception {
        mvc.perform(get("/nowhere"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void missing_resource_returns_404() throws Exception {
        mvc.perform(get("/probe?id=7"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"))
                .andExpect(jsonPath("$.detail").value("Không tìm thấy sản phẩm: 7"));
    }

    @Test
    void wrong_method_returns_405() throws Exception {
        mvc.perform(put("/probe"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
    }

    @Test
    void wrong_content_type_returns_415() throws Exception {
        mvc.perform(post("/probe").contentType(MediaType.TEXT_PLAIN).content("x"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_MEDIA_TYPE"));
    }

    @Test
    void business_error_keeps_its_own_status_and_code() throws Exception {
        mvc.perform(get("/probe/business"))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.code").value("OUT_OF_PROBES"))
                .andExpect(jsonPath("$.detail").value("Chỉ còn 0 lượt"));
    }

    @Test
    void optimistic_lock_returns_409() throws Exception {
        mvc.perform(get("/probe/conflict"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONCURRENT_UPDATE"));
    }

    @Test
    void unexpected_error_returns_500_without_details() throws Exception {
        mvc.perform(get("/probe/boom"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(content().string(not(containsString("secret-db-detail"))))
                .andExpect(content().string(not(containsString("Exception"))));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/nowhere", "/probe", "/probe/conflict", "/probe/boom"})
    void every_error_has_request_id(String url) throws Exception {
        var result = mvc.perform(get(url).header("X-Request-Id", "abc12345-x"))
                .andExpect(jsonPath("$.requestId").value("abc12345-x"))
                .andReturn();
        assertThat(result.getResponse().getHeader("X-Request-Id")).isEqualTo("abc12345-x");
    }
}
