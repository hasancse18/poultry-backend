package com.poultrysaas.common;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.poultrysaas.auth.dto.LoginRequest;
import com.poultrysaas.common.entity.Status;
import com.poultrysaas.common.security.UserPrincipal;
import com.poultrysaas.user.entity.Role;
import com.poultrysaas.user.entity.User;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public abstract class AbstractIntegrationTest {

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;

    @Autowired
    protected TestDataFactory fixtures;

    protected String loginToken(String username, String password) throws Exception {
        String body = login(username, password)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return accessToken(body);
    }

    protected ResultActions login(String username, String password) throws Exception {
        return mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(username, password))));
    }

    protected String accessToken(String loginResponseBody) throws Exception {
        return objectMapper.readTree(loginResponseBody).path("data").path("accessToken").asText();
    }

    protected ResultActions getAuthed(String token, String uri) throws Exception {
        return mockMvc.perform(get(uri).header(HttpHeaders.AUTHORIZATION, bearer(token)));
    }

    protected ResultActions performAuthed(MockHttpServletRequestBuilder builder, String token) throws Exception {
        return mockMvc.perform(builder.header(HttpHeaders.AUTHORIZATION, bearer(token)));
    }

    protected String bearer(String token) {
        return "Bearer " + token;
    }

    /**
     * Sets the SecurityContext for the current thread so deferred JPA audit
     * flushes (e.g. @LastModifiedBy on a @Transactional test) resolve the
     * acting principal after a MockMvc request has completed.
     */
    protected void loginAs(User user) {
        UserPrincipal principal = UserPrincipal.builder()
                .id(user.getId())
                .username(user.getUsername())
                .fullName(user.getFullName())
                .organizationId(user.getOrganizationId())
                .dealerId(user.getDealerId())
                .farmerId(user.getFarmerId())
                .enabled(user.getStatus() == Status.ACTIVE)
                .roles(user.getRoles().stream().map(Role::getName).collect(Collectors.toSet()))
                .build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
    }
}
