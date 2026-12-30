package com.subart.order.infrastructure;

import com.subart.order.domain.entitlement.RentalEntitlement;
import com.subart.order.domain.order.OrderItem;
import com.subart.order.domain.order.OrderItemStatus;
import com.subart.order.domain.order.OrderStatus;
import jakarta.persistence.EntityManager;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// 실제 PostgreSQL에 마이그레이션을 적용해 확인한다. Docker가 떠 있어야 한다.
@Testcontainers
@SpringBootTest(properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.jpa.hibernate.ddl-auto=validate"
})
@Transactional
class OrderSchemaMigrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    private static final Pattern QUOTED_VALUE = Pattern.compile("'([^']*)'");

    private final UUID memberId = UUID.randomUUID();
    private final UUID unitId = UUID.randomUUID();

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Autowired
    EntityManager entityManager;

    @Test
    @DisplayName("Flyway로 만든 테이블이 엔터티와 맞는다")
    void contextLoads() {
    }

    @Test
    @DisplayName("DB에서 읽은 엔터티의 식별자는 새로 만든 값이 아니라 저장된 값이다")
    void keepsStoredIdWhenLoaded() {
        UUID orderItemId = insertOrderItem("PENDING");

        OrderItem item = entityManager.createQuery("select i from OrderItem i join fetch i.order where i.memberId = :memberId", OrderItem.class)
                .setParameter("memberId", memberId)
                .getSingleResult();

        assertThat(item.getId()).isEqualTo(orderItemId);
        assertThat(item.getOrder().getId()).isEqualTo(jdbcTemplate.queryForObject(
                "SELECT order_id FROM order_item WHERE id = ?", UUID.class, orderItemId));
    }

    // validate는 CHECK를 검사하지 않는다. enum만 바꾸고 마이그레이션을 빠뜨리면 이 테스트가 잡는다
    @ParameterizedTest(name = "{0}.status")
    @MethodSource("statusColumns")
    @DisplayName("CHECK 제약의 허용값이 Java enum과 같다")
    void checkConstraintMatchesEnum(String table, Enum<?>[] values) {
        String definition = jdbcTemplate.queryForObject(
                "SELECT pg_get_constraintdef(oid) FROM pg_constraint WHERE conrelid = to_regclass(?) AND conname = ?",
                String.class, table, "ck_" + table + "_status");

        List<String> allowed = QUOTED_VALUE.matcher(definition).results()
                .map((MatchResult match) -> match.group(1))
                .toList();
        assertThat(allowed).containsExactlyInAnyOrderElementsOf(Arrays.stream(values).map(Enum::name).toList());
    }

    static Stream<Arguments> statusColumns() {
        return Stream.of(
                Arguments.of("orders", OrderStatus.values()),
                Arguments.of("order_item", OrderItemStatus.values())
        );
    }

    @Test
    @DisplayName("같은 회원과 회차의 결제 대기 항목은 하나만 저장된다")
    void rejectsSecondPendingItem() {
        insertOrderItem("PENDING");

        assertThatThrownBy(() -> insertOrderItem("PENDING"))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("uq_order_item_member_unit_pending");
    }

    @Test
    @DisplayName("앞 항목이 결제 대기가 아니면 같은 회차를 다시 저장할 수 있다")
    void allowsPendingItemAfterFinishedOnes() {
        insertOrderItem("CANCELED");
        insertOrderItem("REFUNDED");
        insertOrderItem("PENDING");

        assertThat(jdbcTemplate.queryForObject(
                "SELECT count(*) FROM order_item WHERE member_id = ?", Long.class, memberId)).isEqualTo(3);
    }

    @ParameterizedTest(name = "{0}: {1}")
    @CsvSource(quoteCharacter = '"', value = {
            "orders, total_amount = 0, ck_orders_total_amount",
            "order_item, price = 0, ck_order_item_price",
            "order_item, duration_seconds = 0, ck_order_item_duration_seconds",
            "order_item, ends_at = NULL, ck_order_item_ends_at",
            "order_item, status = 'CANCELED', ck_order_item_ends_at"
    })
    @DisplayName("0 이하의 금액과 대여 시간, 상태와 맞지 않는 대여 종료 시각을 거부한다")
    void rejectsInvalidValues(String table, String assignment, String constraint) {
        insertOrderItem("PAID");

        assertThatThrownBy(() -> jdbcTemplate.update("UPDATE " + table + " SET " + assignment))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining(constraint);
    }

    @Test
    @DisplayName("이용권을 저장하고 다시 읽으면 값이 그대로다")
    void savesRentalEntitlement() {
        UUID orderItemId = insertOrderItem("PAID");
        RentalEntitlement created = RentalEntitlement.create(orderItemId, memberId, unitId, Instant.parse("2026-12-28T08:00:00Z"), Instant.parse("2026-12-31T08:00:00Z"));
        entityManager.persist(created);
        entityManager.flush();
        entityManager.clear();

        RentalEntitlement found = entityManager.find(RentalEntitlement.class, created.getId());

        assertThat(found.getOrderItemId()).isEqualTo(orderItemId);
        assertThat(found.getMemberId()).isEqualTo(memberId);
        assertThat(found.getUnitId()).isEqualTo(unitId);
        assertThat(found.getStartsAt()).isEqualTo(Instant.parse("2026-12-28T08:00:00Z"));
        assertThat(found.getEndsAt()).isEqualTo(Instant.parse("2026-12-31T08:00:00Z"));
        assertThat(found.getFirstReadAt()).isNull();
        assertThat(found.getRevokedAt()).isNull();
        assertThat(found.getEventSequence()).isEqualTo(1);
        assertThat(found.isNew()).isFalse();
    }

    @Test
    @DisplayName("주문 항목 하나에 이용권은 하나만 저장된다")
    void rejectsSecondRentalEntitlement() {
        UUID orderItemId = insertOrderItem("PAID");
        entityManager.persist(RentalEntitlement.create(orderItemId, memberId, unitId, Instant.parse("2026-12-28T08:00:00Z"), Instant.parse("2026-12-31T08:00:00Z")));
        entityManager.persist(RentalEntitlement.create(orderItemId, memberId, unitId, Instant.parse("2026-12-28T08:00:00Z"), Instant.parse("2026-12-31T08:00:00Z")));

        assertThatThrownBy(() -> entityManager.flush())
                .isInstanceOf(ConstraintViolationException.class)
                .hasMessageContaining("uq_rental_entitlement_order_item");
    }

    @Test
    @DisplayName("없는 주문 항목의 이용권을 거부한다")
    void rejectsRentalEntitlementWithoutOrderItem() {
        entityManager.persist(RentalEntitlement.create(UUID.randomUUID(), memberId, unitId, Instant.parse("2026-12-28T08:00:00Z"), Instant.parse("2026-12-31T08:00:00Z")));

        assertThatThrownBy(() -> entityManager.flush())
                .isInstanceOf(ConstraintViolationException.class)
                .hasMessageContaining("fk_rental_entitlement_order_item");
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({
            "ends_at = starts_at, ck_rental_entitlement_period",
            "event_sequence = 0, ck_rental_entitlement_event_sequence"
    })
    @DisplayName("끝이 시작보다 뒤가 아닌 기간과 1보다 작은 이벤트 순번을 DB가 거부한다")
    void rejectsInvalidRentalEntitlement(String assignment, String constraint) {
        entityManager.persist(RentalEntitlement.create(insertOrderItem("PAID"), memberId, unitId, Instant.parse("2026-12-28T08:00:00Z"), Instant.parse("2026-12-31T08:00:00Z")));
        entityManager.flush();

        assertThatThrownBy(() -> jdbcTemplate.update("UPDATE rental_entitlement SET " + assignment))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining(constraint);
    }

    private UUID insertOrderItem(String status) {
        UUID orderId = UUID.randomUUID();
        UUID orderItemId = UUID.randomUUID();
        jdbcTemplate.update("""
                INSERT INTO orders (id, member_id, order_no, total_amount, status, created_at)
                VALUES (?, ?, ?, 700, 'PENDING', now())
                """, orderId, memberId, orderId.toString());
        jdbcTemplate.update("""
                INSERT INTO order_item (id, order_id, member_id, unit_id, creator_id, price, duration_seconds, status, ends_at)
                VALUES (?, ?, ?, ?, ?, 700, 259200, ?, CASE WHEN ? THEN now() + interval '72 hours' END)
                """, orderItemId, orderId, memberId, unitId, UUID.randomUUID(), status, List.of("PAID", "REFUNDED").contains(status));
        return orderItemId;
    }
}
