package com.issora.core.test;

import com.issora.core.rest.PublicRestException;
import com.issora.core.rest.mvc.IssoraMvcExceptionHandler;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Min;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MvcExceptionHandlerSmokeTest.ExampleController.class)
@ContextConfiguration(classes = {MvcExceptionHandlerSmokeTest.ExampleController.class,
        MvcExceptionHandlerSmokeTest.OptInConfiguration.class})
@ExtendWith(OutputCaptureExtension.class)
class MvcExceptionHandlerSmokeTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void returnsFieldValidationWhenControllerIsNotInvoked() throws Exception {
        mvc.perform(post("/mvc/input").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().json("""
                        {"isSuccess":false,"message":"Validation failed",
                         "errors":["name: Required."],"data":null}
                        """, JsonCompareMode.STRICT));
    }

    @Test
    void neverExposesUnreadableJson() throws Exception {
        mvc.perform(post("/mvc/input").contentType(MediaType.APPLICATION_JSON).content("{private diagnostics"))
                .andExpect(status().isBadRequest())
                .andExpect(content().json("""
                        {"isSuccess":false,"message":"Bad request",
                         "errors":["Invalid request body"],"data":null}
                        """, JsonCompareMode.STRICT));
    }

    @Test
    void reportsOnlyTheMissingParameterName() throws Exception {
        mvc.perform(get("/mvc/parameter"))
                .andExpect(status().isBadRequest())
                .andExpect(content().json("""
                        {"isSuccess":false,"message":"Bad request",
                         "errors":["Required parameter: query"],"data":null}
                        """, JsonCompareMode.STRICT));
    }

    @Test
    void identifiesAnInvalidParameterWithoutPublishingTheSuppliedValue() throws Exception {
        mvc.perform(get("/mvc/parameter").param("query", "ok").param("page", "private-value"))
                .andExpect(status().isBadRequest())
                .andExpect(content().json("""
                        {"isSuccess":false,"message":"Bad request",
                         "errors":["Invalid parameter: page (expected Integer)"],"data":null}
                        """, JsonCompareMode.STRICT));
    }

    @Test
    void formatsMethodParameterValidation() throws Exception {
        mvc.perform(get("/mvc/parameter").param("query", "ok").param("page", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(content().json("""
                        {"isSuccess":false,"message":"Validation failed",
                         "errors":["page: Must be positive."],"data":null}
                        """, JsonCompareMode.STRICT));
    }

    @Test
    void preservesAllowedMethodsAndProvidesActionableDetails() throws Exception {
        mvc.perform(post("/mvc/parameter"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().string("Allow", org.hamcrest.Matchers.containsString("GET")))
                .andExpect(content().json("""
                        {"isSuccess":false,"message":"Method not allowed",
                         "errors":["Allowed methods: GET"],"data":null}
                        """, JsonCompareMode.STRICT));
    }

    @Test
    void describesSupportedMediaTypesWithoutPublishingParserDiagnostics() throws Exception {
        mvc.perform(post("/mvc/input").contentType(MediaType.TEXT_PLAIN).content("private-value"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(content().json("""
                        {"isSuccess":false,"message":"Unsupported media type",
                         "errors":["Supported media types: application/json, application/*+json"],"data":null}
                        """, JsonCompareMode.STRICT));
    }

    @Test
    void keepsAReal404InsteadOfTurningItIntoABadRequest() throws Exception {
        mvc.perform(get("/mvc/not-found"))
                .andExpect(status().isNotFound())
                .andExpect(content().json("""
                        {"isSuccess":false,"message":"Resource not found","errors":[],"data":null}
                        """, JsonCompareMode.STRICT));
    }

    @Test
    void preservesPublicErrorsThrownOutsideASupplier() throws Exception {
        mvc.perform(get("/mvc/public"))
                .andExpect(status().isConflict())
                .andExpect(content().json("""
                        {"isSuccess":false,"message":"No se puede cancelar","code":"DELIVERED",
                         "errors":["El pedido ya fue entregado."],"data":null}
                        """, JsonCompareMode.STRICT));
    }

    @Test
    void logsUnexpectedExceptionsWithoutExposingTheirDetails(CapturedOutput output) throws Exception {
        mvc.perform(get("/mvc/unexpected"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().json("""
                        {"isSuccess":false,"message":"Internal server error",
                         "errors":["An error has occurred"],"data":null}
                        """, JsonCompareMode.STRICT));
        assertTrue(output.getOut().contains("private diagnostic"));
    }

    @Configuration
    @Import(IssoraMvcExceptionHandler.class)
    static class OptInConfiguration {
    }

    @RestController
    static class ExampleController {
        record Input(@NotBlank(message = "Required.") String name) {
        }

        @PostMapping("/mvc/input")
        String input(@Valid @RequestBody Input input) {
            return input.name();
        }

        @GetMapping("/mvc/parameter")
        String parameter(@RequestParam("query") String query,
                         @RequestParam(value = "page", defaultValue = "1") @Min(value = 1, message = "Must be positive.")
                         Integer page) {
            return query;
        }

        @GetMapping("/mvc/public")
        String publicError() {
            throw PublicRestException.of(HttpStatus.CONFLICT, "No se puede cancelar",
                    List.of("El pedido ya fue entregado."), "DELIVERED");
        }

        @GetMapping("/mvc/unexpected")
        String unexpected() {
            throw new IllegalStateException("private diagnostic");
        }
    }
}
