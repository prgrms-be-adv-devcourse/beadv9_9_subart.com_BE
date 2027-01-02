package com.subart.order.presentation.cart;

import com.subart.order.TestIds;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// 장바구니 API를 컨트롤러에서 실제 PostgreSQL까지 이어서 본다. Docker가 떠 있어야 한다.
// 유니크 위반이 나면 트랜잭션이 끝나므로 테스트를 트랜잭션으로 묶지 않는다. 테스트마다 다른 회원을 써서 서로 섞이지 않는다.
@Testcontainers
@SpringBootTest(properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class CartApiTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    private final Long memberId = TestIds.next();
    private final Long unitId = TestIds.next();

    @Autowired
    WebApplicationContext context;

    MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    @DisplayName("담은 회차를 최근에 담은 순서로 돌려준다")
    void listsRecentFirst() throws Exception {
        Long later = TestIds.next();
        String first = add(memberId, unitId).andExpect(status().isCreated())
                .andExpect(jsonPath("$.unitId").value(unitId))
                .andReturn().getResponse().getContentAsString();
        String second = add(memberId, later).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        // 담을 때 받은 본문과 조회한 항목이 시각까지 같다
        cart(memberId).andExpect(status().isOk())
                .andExpect(content().json("[" + second + "," + first + "]", JsonCompareMode.STRICT));
    }

    @Test
    @DisplayName("담은 것이 없으면 빈 배열이다")
    void returnsEmptyArray() throws Exception {
        cart(memberId).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    @DisplayName("D2. 같은 회차를 두 번 담으면 409이고 항목은 하나다")
    void rejectsDuplicate() throws Exception {
        add(memberId, unitId).andExpect(status().isCreated());

        add(memberId, unitId).andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("CART_ITEM_DUPLICATED"));
        cart(memberId).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    @DisplayName("회차를 빼면 내 장바구니에서만 사라지고, 다시 빼도 204다")
    void removesOnlyMyItem() throws Exception {
        Long other = TestIds.next();
        Long kept = TestIds.next();
        add(memberId, unitId);
        add(memberId, kept);
        add(other, unitId);

        remove(unitId).andExpect(status().isNoContent());
        remove(unitId).andExpect(status().isNoContent());

        cart(memberId).andExpect(jsonPath("$[*].unitId", contains(kept)));
        cart(other).andExpect(jsonPath("$[*].unitId", contains(unitId)));
    }

    @Test
    @DisplayName("memberId 헤더가 없으면 401, 숫자가 아니면 400이다")
    void checksMemberHeader() throws Exception {
        mockMvc.perform(get("/orders/cart")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("LOGIN_REQUIRED"));
        mockMvc.perform(get("/orders/cart").header("memberId", "abc")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test
    @DisplayName("unitId가 없으면 VALIDATION_FAILED, 형식이 틀리면 BAD_REQUEST다")
    void checksUnitId() throws Exception {
        addBody(memberId, "{}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[0].field").value("unitId"));
        addBody(memberId, "{\"unitId\": \"abc\"}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
        mockMvc.perform(delete("/orders/cart/items/abc").header("memberId", memberId)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    private ResultActions cart(Long member) throws Exception {
        return mockMvc.perform(get("/orders/cart").header("memberId", member));
    }

    private ResultActions add(Long member, Long unit) throws Exception {
        return addBody(member, "{\"unitId\": " + unit + "}");
    }

    private ResultActions addBody(Long member, String body) throws Exception {
        return mockMvc.perform(post("/orders/cart/items").header("memberId", member)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions remove(Long unit) throws Exception {
        return mockMvc.perform(delete("/orders/cart/items/{unitId}", unit).header("memberId", memberId));
    }
}
