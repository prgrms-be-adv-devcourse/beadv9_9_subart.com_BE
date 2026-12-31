package com.subart.user.application.creator;

import com.subart.common.error.BusinessException;
import com.subart.user.application.user.UserService;
import com.subart.user.presentation.creator.CreatorController;
import com.subart.user.common.exception.EntityNotFoundException;
import com.subart.user.domain.creator.Creator;
import com.subart.user.domain.user.Role;
import com.subart.user.domain.user.UserStatus;
import com.subart.user.domain.user.User;
import com.subart.user.domain.user.UserRepository;
import com.subart.user.infrastructure.user.UserRepositoryAdapter;
import com.subart.user.common.exception.GlobalExceptionHandler;
import jakarta.persistence.EntityManager;
import org.springframework.http.MediaType;
import org.springframework.test.json.JsonCompareMode;
import com.subart.user.presentation.user.UserController;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DataJpaTest(properties = {
    "spring.config.name=user-aggregate-test",
    "spring.cloud.config.enabled=false",
    "spring.jpa.hibernate.ddl-auto=validate"
})
@Import({UserRepositoryAdapter.class, UserService.class, CreatorService.class})
class UserAggregateTest {
    @Autowired UserRepository users;
    @Autowired UserService service;
    @Autowired CreatorService creators;
    @Autowired EntityManager em;

    private Long register() {
        return users.save(User.register("one@example.com", "이름", "01012345678", "닉네임")).getId();
    }

    @Test
    void eligibilityUsesOwnerStatusAndImmutableRoles() {
        User user = users.findById(register()).orElseThrow();
        Long id = user.getId();
        Creator creator = Creator.register(id);
        var before = user.rolesSnapshot();
        user.becomeCreator();
        var roles = user.rolesSnapshot();
        assertThrows(UnsupportedOperationException.class, () -> roles.remove(Role.CREATOR));
        assertFalse(creator.canPublishAndSell(id, UserStatus.ACTIVE, before));
        assertFalse(creator.canPublishAndSell(id + 1, UserStatus.ACTIVE, roles));
        assertFalse(creator.canPublishAndSell(id, UserStatus.WITHDRAWN, roles));
        assertTrue(creator.canPublishAndSell(id, UserStatus.ACTIVE, roles));
    }

    @Test
    void malformedRegistrationReturnsFieldViolations() throws Exception {
        mvc().perform(post("/internal/users").contentType(MediaType.APPLICATION_JSON).content("""
            {"email":"bad@","name":"  ","phoneNumber":"010-ABCD","nickname":" "}
            """))
            .andExpect(status().isBadRequest())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
            .andExpect(jsonPath("$.errors[*].field").value(org.hamcrest.Matchers.containsInAnyOrder(
                "email", "name", "phoneNumber", "nickname")));
    }

    @Test
    void registrationValidatesRequiredFieldsAndLength() throws Exception {
        mvc().perform(post("/internal/users").contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        mvc().perform(post("/internal/users").contentType(MediaType.APPLICATION_JSON).content("""
            {"email":"a@example.com","name":"%s","phoneNumber":"010-1234-5678","nickname":"닉네임"}
            """.formatted("가".repeat(256))))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors[0].field").value("name"));
    }

    @Test
    void newMemberHasOnlyUserRole() {
        Long id = register();
        em.flush();
        em.clear();
        assertTrue(users.findById(id).orElseThrow().hasRole(Role.USER));
        assertThrows(CreatorNotFoundException.class, () -> creators.findByUserId(id));
    }

    @Test
    void creatorKeepsAccountAndProfileAcrossRepeatedRequests() {
        Long id = register();
        Long creatorId = creators.register(id).creatorId();
        assertNotNull(creatorId);
        assertEquals(creatorId, creators.register(id).creatorId());
        em.flush();
        em.clear();
        User creator = users.findById(id).orElseThrow();
        assertTrue(creator.hasRole(Role.USER));
        assertTrue(creator.hasRole(Role.CREATOR));
        assertTrue(creators.findByUserId(id).active());
        assertEquals(creatorId, creators.findByUserId(id).creatorId());
        assertEquals("닉네임", service.getMyProfile(id).nickname());
    }

    @Test
    void withdrawnMemberCannotBecomeCreator() {
        Long id = register();
        withdraw(id);
        assertThrows(IllegalStateException.class, () -> creators.register(id));
    }

    @Test
    void withdrawnCreatorLosesEligibility() {
        Long id = register();
        creators.register(id);
        withdraw(id);
        assertFalse(creators.findByUserId(id).active());
    }

    @Test
    void publishingAndDirectSalesUseTheSameIndependentCreatorId() {
        em.createNativeQuery("""
            INSERT INTO users (id, email, name, phone_number, nickname, status)
            VALUES (90001, 'other@example.com', '이름', '01012345678', '닉네임', 'ACTIVE')
            """).executeUpdate();
        var controller = new CreatorController(creators);
        var registered = controller.register(90001L);
        em.flush();
        em.clear();
        assertNotEquals(90001L, registered.creatorId());
        assertEquals(registered, controller.findCreator(90001L));
    }

    private MockMvc mvc() {
        return MockMvcBuilders.standaloneSetup(new CreatorController(creators), new UserController(service))
            .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    @Test
    void registeredCreatorReturnsCreatorIdAndActive() throws Exception {
        Long id = register();
        Long creatorId = creators.register(id).creatorId();
        mvc().perform(get("/internal/members/{memberId}/creator", id))
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(content().json("""
                {"creatorId":%d,"active":true}
                """.formatted(creatorId), JsonCompareMode.STRICT));
    }

    @Test
    void unknownMemberReturnsMemberNotFound() throws Exception {
        expectNotFound("/internal/members/-1/creator", "MEMBER_NOT_FOUND", "회원을 찾을 수 없습니다.");
    }

    @Test
    void unregisteredCreatorReturnsNotFoundProblem() throws Exception {
        expectNotFound("/internal/members/" + register() + "/creator",
            "CREATOR_NOT_FOUND", "창작자를 찾을 수 없습니다.");
    }

    private void expectNotFound(String path, String code, String detail) throws Exception {
        mvc().perform(get(path))
            .andExpect(status().isNotFound())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(content().json("""
                {"status":404,"title":"Not Found","code":"%s","detail":"%s","instance":"%s"}
                """.formatted(code, detail, path), JsonCompareMode.STRICT));
    }

    @Test
    void unexpectedLookupFailureHidesInternalDetails() throws Exception {
        var failing = org.mockito.Mockito.mock(CreatorService.class);
        org.mockito.Mockito.when(failing.findByUserId(42L)).thenThrow(new RuntimeException("private"));
        MockMvcBuilders.standaloneSetup(new CreatorController(failing))
            .setControllerAdvice(new GlobalExceptionHandler()).build()
            .perform(get("/internal/members/42/creator"))
            .andExpect(status().isInternalServerError())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(content().json("""
                {"status":500,"title":"Internal Server Error","code":"INTERNAL_ERROR",
                 "detail":"서버에서 오류가 발생했습니다.","instance":"/internal/members/42/creator"}
                """, JsonCompareMode.STRICT));
    }

    @Test
    void malformedMemberIdReturnsBadRequest() throws Exception {
        mvc().perform(get("/internal/members/abc/creator"))
            .andExpect(status().isBadRequest())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test
    void memberEndpointsReturnDirectDtosAndSharedProblems() throws Exception {
        var api = mvc();
        var result = api.perform(post("/internal/users").contentType(MediaType.APPLICATION_JSON).content("""
            {"email":"one@example.com","name":"이름","phoneNumber":"01012345678","nickname":"닉네임"}
            """)).andExpect(status().isCreated()).andReturn();
        Long id = em.createQuery("select u.id from User u where u.email = 'one@example.com'", Long.class)
            .getSingleResult();
        // 서버 안에서 부르는 응답에도 이메일·이름·전화번호를 담지 않는다.
        content().json("""
            {"id":%d}
            """.formatted(id), JsonCompareMode.STRICT).match(result);
        // 회원 ID로 개인정보를 조회하던 주소는 없앴다.
        api.perform(get("/users/{userId}", id)).andExpect(status().isNotFound());
        api.perform(get("/users/me").header("memberId", id)).andExpect(status().isOk())
            .andExpect(content().json("""
                {"nickname":"닉네임","status":"ACTIVE"}
                """, JsonCompareMode.STRICT));
    }

    @Test
    void creatorRegistrationReturnsDirectDtoAndSharedProblems() throws Exception {
        Long id = register();
        mvc().perform(post("/creators").header("memberId", id))
            .andExpect(status().isOk())
            .andExpect(content().json("""
                {"creatorId":%d,"active":true}
                """.formatted(creators.findByUserId(id).creatorId()), JsonCompareMode.STRICT));
        mvc().perform(post("/creators")).andExpect(status().isUnauthorized())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.code").value("LOGIN_REQUIRED"));
    }

    @Test
    void requesterIsIdentifiedOnlyByMemberIdHeader() throws Exception {
        Long id = register();
        // 게이트웨이를 거치지 않았거나 로그인하지 않은 요청에는 memberId가 없다.
        mvc().perform(get("/users/me").principal(id::toString))
            .andExpect(status().isUnauthorized())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.code").value("LOGIN_REQUIRED"));
        mvc().perform(get("/users/me").header("memberId", "abc"))
            .andExpect(status().isBadRequest())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
        mvc().perform(post("/creators").header("memberId", "abc"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test
    void anonymousRegistrationIsRejected() {
        var controller = new CreatorController(creators);
        assertThrows(BusinessException.class, () -> controller.register(null));
    }

    @Test
    void endingQualificationPreservesAccountAndCreatorIdentity() {
        Long id = register();
        Long creatorId = creators.register(id).creatorId();
        creators.endQualification(id);
        em.flush();
        em.clear();

        var info = creators.findByUserId(id);
        assertEquals(creatorId, info.creatorId());
        assertFalse(info.active());
        assertTrue(users.findById(id).orElseThrow().hasRole(Role.USER));
        assertEquals("닉네임", service.getMyProfile(id).nickname());
        assertEquals(com.subart.user.domain.user.UserStatus.ACTIVE, service.getMyProfile(id).status());
    }

    @Test
    void creatorRoleChangesKeepAdminRole() {
        Long id = register();
        makeAdmin(id);
        creators.register(id);
        em.flush();
        em.clear();
        User both = users.findById(id).orElseThrow();
        assertEquals(java.util.Set.of(Role.USER, Role.CREATOR, Role.ADMIN), both.rolesSnapshot());

        creators.endQualification(id);
        em.flush();
        em.clear();
        assertEquals(java.util.Set.of(Role.USER, Role.ADMIN), users.findById(id).orElseThrow().rolesSnapshot());
    }

    @Test
    void rolesWithoutMemberRoleAreRejected() {
        Long id = register();
        em.flush();
        assertThrows(RuntimeException.class, () -> em.createNativeQuery(
                "UPDATE users SET roles = ARRAY['ADMIN'] WHERE id = ?1")
            .setParameter(1, id).executeUpdate());
    }

    private void makeAdmin(Long id) {
        em.flush();
        em.createNativeQuery("UPDATE users SET roles = ARRAY['USER', 'ADMIN'] WHERE id = ?1")
            .setParameter(1, id).executeUpdate();
        em.clear();
    }

    private void withdraw(Long id) {
        em.flush();
        em.createNativeQuery("UPDATE users SET status = 'WITHDRAWN' WHERE id = ?1")
            .setParameter(1, id).executeUpdate();
        em.clear();
    }

    @Test
    void unknownUserCannotBecomeCreator() {
        assertThrows(EntityNotFoundException.class, () -> creators.register(-1L));
    }
}
