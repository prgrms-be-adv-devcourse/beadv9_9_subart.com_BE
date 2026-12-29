package com.subart.order.infrastructure;

import com.subart.common.error.BusinessException;
import com.subart.order.application.order.UnitSnapshot;
import com.subart.order.domain.OrderErrorCode;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.params.provider.Arguments.arguments;

// content-service 자리에 작은 HTTP 서버를 띄우고, 서비스 이름으로 찾아 실제로 호출한다. DB는 쓰지 않는다.
@SpringBootTest(classes = {ContentClientConfig.class, ContentUnitReader.class}, webEnvironment = SpringBootTest.WebEnvironment.NONE, properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.http.serviceclient.content-service.base-url=lb://content-service",
        "spring.http.serviceclient.content-service.connect-timeout=1s",
        "spring.http.serviceclient.content-service.read-timeout=300ms"
})
@EnableAutoConfiguration(excludeName = {
        "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration",
        "org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration",
        "org.springframework.boot.flyway.autoconfigure.FlywayAutoConfiguration"
})
class ContentUnitReaderTest {

    static final HttpServer SERVER = start();

    static final UUID UNIT_1 = UUID.randomUUID();
    static final UUID UNIT_2 = UUID.randomUUID();
    static final UUID CREATOR_ID = UUID.randomUUID();

    volatile URI requested;

    @Autowired
    ContentUnitReader reader;

    @DynamicPropertySource
    static void instance(DynamicPropertyRegistry registry) {
        registry.add("spring.cloud.discovery.client.simple.instances.content-service[0].uri",
                () -> "http://localhost:" + SERVER.getAddress().getPort());
    }

    @AfterEach
    void clear() {
        SERVER.removeContext("/");
    }

    @Test
    @DisplayName("여러 회차를 한 번에 묻고, 받은 값을 그대로 옮긴다")
    void readsUnits() {
        answer(200, 0, """
                [{"unitId":"%s","creatorId":"%s","price":700.00,"durationSeconds":259200,"onSale":true},
                 {"unitId":"%s","creatorId":"%s","price":null,"durationSeconds":259200,"onSale":false}]
                """.formatted(UNIT_1, CREATOR_ID, UNIT_2, CREATOR_ID));

        List<UnitSnapshot> units = reader.findAll(List.of(UNIT_1, UNIT_2));

        assertThat(requested).hasToString("/internal/contents/sellable?unitIds=" + UNIT_1 + "&unitIds=" + UNIT_2);
        assertThat(units).containsExactly(
                new UnitSnapshot(UNIT_1, CREATOR_ID, new BigDecimal("700.00"), 259_200, true),
                new UnitSnapshot(UNIT_2, CREATOR_ID, null, 259_200, false));
    }

    @Test
    @DisplayName("없는 회차는 결과에서 빠진다")
    void skipsMissingUnits() {
        answer(200, 0, "[]");

        assertThat(reader.findAll(List.of(UNIT_1))).isEmpty();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("brokenAnswers")
    @DisplayName("약속과 다른 응답이 오면 회차를 확인하지 못한 것으로 본다")
    void rejectsBrokenAnswer(String name, String json) {
        answer(200, 0, json);

        assertLookupFailed(UNIT_1, UNIT_2);
    }

    static Stream<Arguments> brokenAnswers() {
        String good = unit(UNIT_1, CREATOR_ID, "700", 259_200);
        return Stream.of(
                arguments("요청하지 않은 회차", "[" + good + "," + unit(UUID.randomUUID(), CREATOR_ID, "700", 259_200) + "]"),
                arguments("같은 회차가 두 번", "[" + good + "," + good + "]"),
                arguments("파는 회차에 가격이 없음", "[" + unit(UNIT_1, CREATOR_ID, "null", 259_200) + "]"),
                arguments("파는 회차의 가격이 0", "[" + unit(UNIT_1, CREATOR_ID, "0", 259_200) + "]"),
                arguments("파는 회차에 창작자가 없음", "[" + unit(UNIT_1, null, "700", 259_200) + "]"),
                arguments("대여 시간이 0", "[" + unit(UNIT_1, CREATOR_ID, "700", 0) + "]"),
                arguments("필드가 빠짐", "[{\"unitId\":\"" + UNIT_1 + "\"}]"),
                arguments("빈 본문", ""),
                arguments("null", "null"),
                arguments("null이 든 목록", "[null]"));
    }

    @Test
    @DisplayName("content-service가 5xx로 답하면 회차를 확인하지 못한 것으로 본다")
    void failsOnServerError() {
        answer(503, 0, "");

        assertLookupFailed(UNIT_1);
    }

    @Test
    @DisplayName("제한 시간 안에 답이 없으면 기다리지 않는다")
    void failsOnTimeout() {
        answer(200, 1500, "[]");

        assertLookupFailed(UNIT_1);
    }

    private void assertLookupFailed(UUID... unitIds) {
        assertThatThrownBy(() -> reader.findAll(List.of(unitIds)))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(OrderErrorCode.UNIT_LOOKUP_FAILED));
    }

    private static String unit(UUID unitId, UUID creatorId, String price, long durationSeconds) {
        String creator = creatorId == null ? "null" : "\"" + creatorId + "\"";
        return """
                {"unitId":"%s","creatorId":%s,"price":%s,"durationSeconds":%d,"onSale":true}""".formatted(unitId, creator, price, durationSeconds);
    }

    private void answer(int status, long delayMillis, String json) {
        SERVER.createContext("/", exchange -> {
            requested = exchange.getRequestURI();
            try {
                Thread.sleep(delayMillis);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            byte[] body = json.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, body.length == 0 ? -1 : body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
    }

    private static HttpServer start() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
            server.setExecutor(Executors.newCachedThreadPool(task -> {
                Thread thread = new Thread(task);
                thread.setDaemon(true);
                return thread;
            }));
            server.start();
            return server;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
