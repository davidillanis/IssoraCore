package com.issora.core.test;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MvcExceptionHandlerSmokeTest.ExampleController.class)
@ContextConfiguration(classes = MvcExceptionHandlerSmokeTest.ExampleController.class)
class MvcExceptionHandlerOptOutTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void dependencyAloneDoesNotInstallTheAdvice() throws Exception {
        mvc.perform(post("/mvc/input").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(result -> assertFalse(result.getResponse().getContentAsString().contains("isSuccess")));
    }
}
