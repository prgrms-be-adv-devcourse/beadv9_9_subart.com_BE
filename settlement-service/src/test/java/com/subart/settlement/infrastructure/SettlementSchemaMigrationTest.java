package com.subart.settlement.infrastructure;

import com.subart.settlement.domain.AdjustmentStatus;
import com.subart.settlement.domain.AllocationStatus;
import com.subart.settlement.domain.MonthlySettlementStatus;
import com.subart.settlement.domain.PayoutEntryType;
import com.subart.settlement.domain.PayoutRequestStatus;
import com.subart.settlement.domain.RevenueSourceType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
@SpringBootTest(properties = {
    "spring.cloud.config.enabled=false",
    "eureka.client.enabled=false",
    "spring.jpa.hibernate.ddl-auto=validate"
})
class SettlementSchemaMigrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgreSQLContainer = new PostgreSQLContainer("postgres:17");

    private static final Pattern QUOTED_VALUE = Pattern.compile("'([^']*)'");

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("Flyway로 만든 테이블이 엔터티와 맞는다")
    void contextLoads() {

    }

    // enum은 DB에 문자열과 CHECK로 저장한다. validate는 CHECK를 검사하지 않으므로,
    // enum에 값을 더하거나 빼고 마이그레이션을 빠뜨리면 이 테스트가 잡는다
    @ParameterizedTest(name = "{0}.{1}")
    @MethodSource("enumColumns")
    @DisplayName("CHECK 제약의 허용값이 Java enum과 같다")
    void checkConstraintMatchesEnum(String table, String column, Class<? extends Enum<?>> enumType) {
        String constraint = "ck_" + table + "_" + column;

        // PostgreSQL이 돌려주는 정의 예: CHECK (((status)::text = ANY ((ARRAY['OPEN'::character varying, ...])::text[])))
        List<String> definitions = jdbcTemplate.queryForList("""
                SELECT pg_get_constraintdef(c.oid)
                FROM pg_constraint c
                WHERE c.contype = 'c'
                  AND c.conrelid = to_regclass(?)
                  AND c.conname = ?
                """, String.class, table, constraint);

        assertThat(definitions).as("CHECK 제약 %s", constraint).hasSize(1);
        assertThat(quotedValues(definitions.get(0)))
                .as("%s의 허용값과 %s", constraint, enumType.getSimpleName())
                .containsExactlyInAnyOrderElementsOf(enumNames(enumType));
    }

    // 엔터티에 @Enumerated 필드를 더하면 여기에도 한 줄 더한다
    static Stream<Arguments> enumColumns() {
        return Stream.of(
                Arguments.of("allocation", "revenue_source_type", RevenueSourceType.class),
                Arguments.of("allocation", "status", AllocationStatus.class),
                Arguments.of("monthly_settlement", "status", MonthlySettlementStatus.class),
                Arguments.of("payout_request", "status", PayoutRequestStatus.class),
                Arguments.of("payout_entry", "entry_type", PayoutEntryType.class),
                Arguments.of("adjustment", "status", AdjustmentStatus.class)
        );
    }

    private static Set<String> quotedValues(String definition) {
        Set<String> values = new LinkedHashSet<>();
        Matcher matcher = QUOTED_VALUE.matcher(definition);
        while (matcher.find()) {
            values.add(matcher.group(1));
        }
        return values;
    }

    private static Set<String> enumNames(Class<? extends Enum<?>> enumType) {
        return Arrays.stream(enumType.getEnumConstants())
                .map(Enum::name)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

}
