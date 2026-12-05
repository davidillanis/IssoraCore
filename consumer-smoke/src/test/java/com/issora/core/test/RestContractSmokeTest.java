package com.issora.core.test;

import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(LookupExampleController.class)
@ContextConfiguration(classes = LookupExampleController.class)
@ExtendWith(OutputCaptureExtension.class)
class RestContractSmokeTest {

    private static final String SUCCESS = """
            {"isSuccess":true,"message":"Successful operation","errors":null,"data":{"id":17}}
            """;

    private static final String NOT_FOUND = """
            {"isSuccess":false,"message":"Resource not found","errors":["Resource not found"],"data":null}
            """;

    private static final String INTERNAL_ERROR = """
            {"isSuccess":false,"message":"Internal server error","errors":["An error has occurred"],"data":null}
            """;

    @Autowired
    private MockMvc mvc;

    @ParameterizedTest(name = "{0} returns {1}")
    @MethodSource("lookupCases")
    void writesTheLookupContract(String id, int expectedStatus, String expectedJson) throws Exception {
        assertResponse("/resources/{id}", id, expectedStatus, expectedJson);
    }

    static Stream<Arguments> lookupCases() {
        return Stream.of(
                arguments("17", 200, SUCCESS),
                arguments("absent", 404, NOT_FOUND),
                arguments("known-missing", 404, NOT_FOUND),
                arguments("public-missing", 404, """
                        {"isSuccess":false,"message":"Resource not found",
                         "errors":["Check the resource number."],"data":null}
                        """),
                arguments("conflict", 409, """
                        {"isSuccess":false,"message":"Conflict",
                         "errors":["The resource is already closed."],"data":null}
                        """),
                arguments("invalid-fields", 400, """
                        {"isSuccess":false,"message":"Invalid fields","code":"INVALID_FIELDS",
                         "errors":["Fix name.","Fix email."],"data":null}
                        """),
                arguments("restricted", 403, """
                        {"isSuccess":false,"message":"This resource is restricted.","errors":[],"data":null}
                        """));
    }

    @ParameterizedTest(name = "{0} returns a generic failure")
    @CsvSource({
            "unexpected, private database diagnostic",
            "null-result, REST lookup returned a null Optional",
            "spring-error, private Spring diagnostic"
    })
    void keepsUnexpectedDiagnosticsInTheServerLog(String id, String diagnostic, CapturedOutput output)
            throws Exception {
        assertResponse("/resources/{id}", id, 500, INTERNAL_ERROR);
        assertTrue(output.getOut().contains("REST lookup failed"));
        assertTrue(output.getOut().contains(diagnostic));
    }

    @ParameterizedTest(name = "legacy {0} returns {1}")
    @MethodSource("legacyCases")
    void keepsTheLegacyStatusAndJsonFromPhaseZero(String id, int expectedStatus, String expectedJson)
            throws Exception {
        assertResponse("/legacy/resources/{id}", id, expectedStatus, expectedJson);
    }

    static Stream<Arguments> legacyCases() {
        return Stream.of(
                arguments("17", 200, SUCCESS),
                arguments("absent", 404, NOT_FOUND),
                arguments("optional", 200, """
                        {"isSuccess":true,"message":"Successful operation","errors":null,"data":null}
                        """),
                arguments("known-missing", 404, NOT_FOUND),
                arguments("conflict", 409, """
                        {"isSuccess":false,"message":"Conflict","errors":["fixture"],"data":null}
                        """),
                arguments("unexpected", 500, INTERNAL_ERROR));
    }

    private void assertResponse(String route, String id, int expectedStatus, String expectedJson) throws Exception {
        mvc.perform(get(route, id).accept(MediaType.APPLICATION_JSON))
                .andExpect(status().is(expectedStatus))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().json(expectedJson, JsonCompareMode.STRICT));
    }
}
