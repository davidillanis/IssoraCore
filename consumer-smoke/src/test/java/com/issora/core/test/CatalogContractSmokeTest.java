package com.issora.core.test;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;

import java.util.stream.Stream;

import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CatalogExampleController.class)
@ContextConfiguration(classes = CatalogExampleController.class)
class CatalogContractSmokeTest {

    private static final String INTERNAL_ERROR = """
            {"isSuccess":false,"message":"Internal server error","errors":["An error has occurred"],"data":null}
            """;

    private static final String INVALID_PAGINATION = """
            {"isSuccess":false,"message":"Invalid pagination","code":"INVALID_PAGINATION",
             "errors":["Sort by id or name and use an offset of at most 20."],"data":null}
            """;

    @Autowired
    private MockMvc mvc;

    @ParameterizedTest
    @MethodSource("creationCases")
    void checksCreation(String payload, int expectedStatus, String expectedJson) throws Exception {
        assertJson(post("/catalog").contentType(MediaType.APPLICATION_JSON).content(payload),
                expectedStatus, expectedJson);
    }

    static Stream<Arguments> creationCases() {
        return Stream.of(
                arguments("{\"name\":\"bread\",\"category\":\"food\"}", 201, """
                        {"isSuccess":true,"message":"Successful operation","errors":null,
                         "data":{"id":31,"name":"bread"}}
                        """),
                arguments("{\"name\":\" \", \"category\":\"food\"}", 400, """
                        {"isSuccess":false,"message":"Validation failed","code":"INVALID_PRODUCT",
                         "errors":["name: Required."],"data":null}
                        """),
                arguments("{\"name\":\"bread\",\"category\":\"restricted\"}", 400, """
                        {"isSuccess":false,"message":"Validation failed","code":"INVALID_PRODUCT",
                         "errors":["productRequest: Category is restricted."],"data":null}
                        """),
                arguments("{\"name\":\" \", \"category\":\"restricted\"}", 400, """
                        {"isSuccess":false,"message":"Validation failed","code":"INVALID_PRODUCT",
                         "errors":["name: Required.","productRequest: Category is restricted."],"data":null}
                        """),
                arguments("{\"name\":\"tea\"}", 409, """
                        {"isSuccess":false,"message":"Product exists","code":"PRODUCT_EXISTS",
                         "errors":["Choose another name."],"data":null}
                        """),
                arguments("{\"name\":\"failure\"}", 500, INTERNAL_ERROR));
    }

    @ParameterizedTest
    @MethodSource("collectionCases")
    void checksList(String prefix, int expectedStatus, String expectedJson) throws Exception {
        assertJson(get("/catalog").param("prefix", prefix), expectedStatus, expectedJson);
    }

    static Stream<Arguments> collectionCases() {
        return Stream.of(
                arguments("t", 200, """
                        {"isSuccess":true,"message":"Successful operation","errors":null,
                         "data":[{"id":17,"name":"tea"}]}
                        """),
                arguments("absent", 200, """
                        {"isSuccess":true,"message":"Successful operation","errors":null,"data":[]}
                        """),
                arguments("restricted", 403, """
                        {"isSuccess":false,"message":"Catalog is restricted","errors":[],"data":null}
                        """),
                arguments("failure", 500, INTERNAL_ERROR));
    }

    @Test
    void keepsTheLegacyEmptyListAt204() throws Exception {
        var result = mvc.perform(get("/legacy/catalog").param("prefix", "absent"))
                .andExpect(request().asyncStarted())
                .andReturn();

        mvc.perform(asyncDispatch(result))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
    }

    @Test
    void defaultsToPageZeroWithTenItemsPerPage() throws Exception {
        assertJson(get("/catalog/page"), 200, firstPage(10));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "101"})
    void usesTheDefaultSizeOutsideTheAllowedRange(String size) throws Exception {
        assertJson(get("/catalog/page").param("size", size), 200, firstPage(10));
    }

    @Test
    void acceptsTheMaximumPageSize() throws Exception {
        assertJson(get("/catalog/page").param("size", "100"), 200, firstPage(100));
    }

    @Test
    void appliesTheAllowedSortFieldAndDirection() throws Exception {
        assertJson(get("/catalog/page").param("size", "2").param("sortBy", "name").param("direction", "DESC"),
                200, """
                        {"isSuccess":true,"message":"Successful operation","errors":null,
                         "data":{"content":[{"id":17,"name":"tea"},{"id":30,"name":"jam"}],
                                 "page":0,"size":2,"totalElements":3,"totalPages":2}}
                        """);
    }

    @Test
    void preservesMetadataOnAnEmptyPageAtTheInclusiveOffsetLimit() throws Exception {
        assertJson(get("/catalog/page").param("page", "2"), 200, """
                {"isSuccess":true,"message":"Successful operation","errors":null,
                 "data":{"content":[],"page":2,"size":10,"totalElements":3,"totalPages":1}}
                """);
    }

    @Test
    void rejectsAnOffsetBeyondTheLimitAndAnUnsupportedSortField() throws Exception {
        assertJson(get("/catalog/page").param("page", "3"), 400, INVALID_PAGINATION);
        assertJson(get("/catalog/page").param("sortBy", "cost"), 400, INVALID_PAGINATION);
    }

    private static String firstPage(int size) {
        return """
                {"isSuccess":true,"message":"Successful operation","errors":null,
                 "data":{"content":[{"id":17,"name":"tea"},{"id":22,"name":"coffee"},{"id":30,"name":"jam"}],
                         "page":0,"size":%d,"totalElements":3,"totalPages":1}}
                """.formatted(size);
    }

    private void assertJson(RequestBuilder request, int expectedStatus, String expectedJson) throws Exception {
        mvc.perform(request)
                .andExpect(status().is(expectedStatus))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().json(expectedJson, JsonCompareMode.STRICT));
    }
}
