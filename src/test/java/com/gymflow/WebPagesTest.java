package com.gymflow;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Renders every page against the demo data, so template mistakes fail the build.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:gymflow-web-test;DB_CLOSE_DELAY=-1",
        "gymflow.seed-demo-data=true"
})
@AutoConfigureMockMvc
class WebPagesTest {

    @Autowired
    MockMvc mvc;

    @Test
    void loginPageIsPublic() throws Exception {
        mvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Sign in")));
    }

    @Test
    void pagesRequireLogin() throws Exception {
        mvc.perform(get("/members"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/", "/members", "/members?q=a&status=ACTIVE", "/members/new", "/members/1", "/members/1/edit",
            "/subscriptions/new?memberId=1", "/payments", "/payments/new", "/payments/new?q=a",
            "/payments/new?memberId=1", "/payments/1/receipt", "/attendance", "/plans", "/plans/new",
            "/plans/1/edit", "/trainers", "/trainers/new", "/trainers/1/edit", "/users", "/users/new", "/profile"
    })
    @WithMockUser(username = "admin", roles = "ADMIN")
    void adminPagesRender(String url) throws Exception {
        mvc.perform(get(url)).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "staff", roles = "STAFF")
    void staffCannotManageAccounts() throws Exception {
        mvc.perform(get("/users")).andExpect(status().isForbidden());
        mvc.perform(get("/plans/new")).andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/", "/members", "/members/1", "/payments", "/attendance", "/plans", "/trainers"})
    @WithMockUser(username = "demo", roles = "VIEWER")
    void viewerCanSeePages(String url) throws Exception {
        mvc.perform(get(url)).andExpect(status().isOk());
    }

    @Test
    void viewerCannotChangeAnything() throws Exception {
        mvc.perform(post("/members").with(user("demo").roles("VIEWER")).with(csrf())
                        .header("Referer", "http://localhost/members/new")
                        .param("firstName", "Should")
                        .param("lastName", "NotSave")
                        .param("phone", "+1 555 1234")
                        .param("status", "ACTIVE"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/members/new"));

        mvc.perform(post("/members/1/delete").with(user("demo").roles("VIEWER")).with(csrf()))
                .andExpect(redirectedUrl("/"));

        mvc.perform(get("/members?q=NotSave").with(user("admin").roles("ADMIN")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("NotSave"))));
    }

    @Test
    void viewerCannotUseOutsideRedirect() throws Exception {
        mvc.perform(post("/payments/1/delete").with(user("demo").roles("VIEWER")).with(csrf())
                        .header("Referer", "https://evil.example.com//phish"))
                .andExpect(redirectedUrl("/"));
    }

    @Test
    void unknownMemberShowsNotFound() throws Exception {
        mvc.perform(get("/members/999999").with(user("admin").roles("ADMIN")))
                .andExpect(status().isNotFound());
    }

    @Test
    void registerMemberThroughTheForm() throws Exception {
        mvc.perform(post("/members").with(user("staff").roles("STAFF")).with(csrf())
                        .param("firstName", "Jane")
                        .param("lastName", "Doe")
                        .param("phone", "+1 555 7777")
                        .param("status", "ACTIVE"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("/members/*"));
    }

    @Test
    void invalidMemberFormShowsErrors() throws Exception {
        mvc.perform(post("/members").with(user("staff").roles("STAFF")).with(csrf())
                        .param("firstName", "")
                        .param("lastName", "")
                        .param("phone", "abc")
                        .param("status", "ACTIVE"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("First name is required")));
    }
}
