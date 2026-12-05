package com.nexus.common.exception;

import com.nexus.common.filter.CorrelationIdFilter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new TestController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .addFilters(new CorrelationIdFilter())
                .build();
    }

    @Test
    void shouldReturn404WithConsistentEnvelopeForResourceNotFound() throws Exception {
        mockMvc.perform(get("/test/not-found").header("X-Correlation-ID", "corr-123"))
                .andExpect(status().isNotFound())
                .andExpect(header().string("X-Correlation-ID", "corr-123"))
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("NX-4040"))
                .andExpect(jsonPath("$.correlationId").value("corr-123"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void shouldReturn400WithFieldViolationsOnValidationError() throws Exception {
        mockMvc.perform(post("/test/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("NX-4001"))
                .andExpect(jsonPath("$.error.details[0].field").value("name"));
    }

    @Test
    void shouldHideInternalDetailsOnUnhandledException() throws Exception {
        mockMvc.perform(get("/test/internal-error"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("NX-5000"))
                .andExpect(jsonPath("$.error.message").value("An unexpected internal error occurred"));
    }

    @RestController
    static class TestController {
        @GetMapping("/test/not-found")
        String notFound() {
            throw new ResourceNotFoundException("Organization", "org-1");
        }

        @PostMapping("/test/validate")
        String validate(@Valid @RequestBody SampleRequest request) {
            return request.name();
        }

        @GetMapping("/test/internal-error")
        String internalError() {
            throw new RuntimeException("Sensitive DB stack detail");
        }
    }

    record SampleRequest(@NotBlank String name) {
    }
}
