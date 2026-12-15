package br.com.panelward;

import br.com.panelward.shared.exception.ConflictException;
import br.com.panelward.shared.exception.ResourceNotFoundException;
import br.com.panelward.shared.health.controller.StatusController;
import br.com.panelward.shared.health.schema.StatusResponse;
import br.com.panelward.shared.health.service.StatusService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.jayway.jsonpath.JsonPath;

import static org.assertj.core.api.Assertions.assertThat;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;

import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(StatusController.class)
@ActiveProfiles("test")
@Import(HttpInfrastructureTest.ValidationProbeController.class)
class HttpInfrastructureTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private StatusService statusService;

    @Test
    void returnsStatusAndRequestId() throws Exception {

        when(statusService.getStatus())
            .thenReturn(new StatusResponse(
                "panel-ward-api",
                "UP"
            ));

        mockMvc.perform(get("/api/status"))

            .andExpect(status().isOk())

            .andExpect(header().exists("X-Request-Id"))

            .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void handlesResourceNotFound() throws Exception {

        when(statusService.getStatus())
            .thenThrow(new ResourceNotFoundException(
                "Recurso não encontrado."
            ));

        mockMvc.perform(get("/api/status"))

            .andExpect(status().isNotFound())

            .andExpect(content().contentTypeCompatibleWith(
                MediaType.APPLICATION_PROBLEM_JSON
            ))

            .andExpect(jsonPath("$.status").value(404))

            .andExpect(jsonPath("$.requestId").isNotEmpty())

            .andExpect(result -> {

                String requestId = JsonPath.read(
                    result.getResponse().getContentAsString(),
                    "$.requestId"
                );

                assertThat(requestId).isEqualTo(
                    result.getResponse().getHeader("X-Request-Id")
                );
            });
    }

    @Test
    void handlesConflict() throws Exception {

        when(statusService.getStatus())
            .thenThrow(new ConflictException(
                "Registro duplicado."
            ));

        mockMvc.perform(get("/api/status"))

            .andExpect(status().isConflict())

            .andExpect(jsonPath("$.status").value(409))

            .andExpect(jsonPath("$.detail")
                .value("Registro duplicado."));
    }

    @Test
    void hidesUnexpectedExceptionDetails() throws Exception {

        when(statusService.getStatus())
            .thenThrow(new IllegalStateException(
                "internal-secret"
            ));

        mockMvc.perform(get("/api/status"))

            .andExpect(status().isInternalServerError())

            .andExpect(jsonPath("$.status").value(500))

            .andExpect(content().string(
                not(containsString("internal-secret"))
            ));
    }

    @Test
    void handlesInvalidRequestBody() throws Exception {

        mockMvc.perform(
            post("/api/_test/validation")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                        "name": "",
                        "month": 15
                    }
                    """)
        )
            .andExpect(status().isBadRequest())

            .andExpect(jsonPath("$.errors.name[0]").exists())

            .andExpect(jsonPath("$.errors.month[0]").exists());
    }

    @Test
    void handlesMalformedJson() throws Exception {

        mockMvc.perform(
            post("/api/_test/validation")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{ invalid json")
        )
            .andExpect(status().isBadRequest())

            .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void handlesInvalidQueryParameter() throws Exception {

        mockMvc.perform(
            get("/api/_test/validation")
                .param("month", "15")
        )
            .andExpect(status().isBadRequest())

            .andExpect(jsonPath("$.errors.month[0]").exists());
    }

    @Test
    void preservesMethodNotAllowedStatus() throws Exception {

        mockMvc.perform(post("/api/status"))

            .andExpect(status().isMethodNotAllowed())

            .andExpect(jsonPath("$.status").value(405));
    }

    @Test
    void allowsAngularOrigin() throws Exception {

        mockMvc.perform(
            options("/api/status")
                .header(
                    HttpHeaders.ORIGIN,
                    "http://localhost:4200"
                )
                .header(
                    HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD,
                    "GET"
                )
        )
            .andExpect(status().isOk())

            .andExpect(header().string(
                HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN,
                "http://localhost:4200"
            ));
    }

    @Test
    void rejectsUnknownOrigin() throws Exception {

        mockMvc.perform(
            options("/api/status")
                .header(
                    HttpHeaders.ORIGIN,
                    "https://example.com"
                )
                .header(
                    HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD,
                    "GET"
                )
        )
            .andExpect(status().isForbidden())

            .andExpect(header().doesNotExist(
                HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN
            ));
    }

    @RestController
    public static class ValidationProbeController {

        @PostMapping("/api/_test/validation")
        public ProbeRequest validate(
                @Valid @RequestBody ProbeRequest request
        ) {
            return request;
        }

        @GetMapping("/api/_test/validation")
        public Integer validateMonth(
                @RequestParam("month")
                @Min(1)
                @Max(12)
                Integer month
        ) {
            return month;
        }
    }

    public record ProbeRequest(

        @NotBlank
        String name,

        @NotNull
        @Min(1)
        @Max(12)
        Integer month

    ) {}
}