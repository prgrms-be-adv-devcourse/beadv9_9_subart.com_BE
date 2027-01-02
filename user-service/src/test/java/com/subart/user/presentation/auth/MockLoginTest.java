package com.subart.user.presentation.auth;

import com.subart.user.application.auth.AccessTokenIssuer;
import com.subart.user.application.auth.AuthService;
import com.subart.user.application.auth.IssuedToken;
import com.subart.user.application.auth.TokenRole;
import com.subart.user.common.exception.GlobalExceptionHandler;
import com.subart.user.domain.user.User;
import com.subart.user.domain.user.UserRepository;
import com.subart.user.infrastructure.user.UserRepositoryAdapter;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DataJpaTest(properties = {
    "spring.config.name=mock-login-test",
    "spring.cloud.config.enabled=false",
    "spring.jpa.hibernate.ddl-auto=validate"
})
@Import(UserRepositoryAdapter.class)
class MockLoginTest {
    @Autowired UserRepository users;
    @Autowired EntityManager em;

    private final List<TokenRole> issuedRoles = new ArrayList<>();
    private final AccessTokenIssuer issuer = (memberId, role) -> {
        issuedRoles.add(role);
        return new IssuedToken("token-" + memberId, Instant.parse("2026-12-31T06:15:00Z"));
    };

    @Test
    void memberGetsUserToken() throws Exception {
        Long id = register("reader@example.com");
        login("{\"memberId\":" + id + "}")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.accessToken").value("token-" + id))
            .andExpect(jsonPath("$.expiresAt").isNotEmpty());
        assertEquals(List.of(TokenRole.USER), issuedRoles);
    }

    @Test
    void adminGetsAdminToken() throws Exception {
        Long id = register("admin@example.com");
        em.flush();
        em.createNativeQuery("UPDATE users SET roles = ARRAY['USER', 'ADMIN'] WHERE id = ?1")
            .setParameter(1, id).executeUpdate();
        em.clear();
        login("{\"memberId\":" + id + "}").andExpect(status().isOk());
        assertEquals(List.of(TokenRole.ADMIN), issuedRoles);
    }

    @Test
    void missingMemberIdIsValidationFailure() throws Exception {
        login("{}")
            .andExpect(status().isBadRequest())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void unknownMemberIsNotFound() throws Exception {
        login("{\"memberId\":-1}")
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.code").value("MEMBER_NOT_FOUND"));
    }

    @Test
    void withdrawnMemberCannotLogIn() throws Exception {
        Long id = register("left@example.com");
        em.flush();
        em.createNativeQuery("UPDATE users SET status = 'WITHDRAWN' WHERE id = ?1")
            .setParameter(1, id).executeUpdate();
        em.clear();
        login("{\"memberId\":" + id + "}")
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.code").value("MEMBER_INACTIVE"));
        assertThat(issuedRoles).isEmpty();
    }

    @Test
    void mockLoginOpensOnlyInLocalProfile() {
        var runner = new ApplicationContextRunner()
            .withBean(AuthService.class, () -> mock(AuthService.class))
            .withUserConfiguration(MockLoginController.class);
        runner.run(context -> assertThat(context).doesNotHaveBean(MockLoginController.class));
        runner.withPropertyValues("spring.profiles.active=local")
            .run(context -> assertThat(context).hasSingleBean(MockLoginController.class));
    }

    private Long register(String email) {
        return users.save(User.register(email, "이름", "01012345678", "닉네임")).getId();
    }

    private ResultActions login(String body) throws Exception {
        MockMvc mvc = MockMvcBuilders
            .standaloneSetup(new MockLoginController(new AuthService(users, issuer)))
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();
        return mvc.perform(post("/auth/mock/login").contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
