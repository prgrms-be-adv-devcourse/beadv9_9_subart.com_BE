package com.subart.order.infrastructure;

import com.subart.common.error.BusinessException;
import com.subart.order.TestIds;
import com.subart.order.domain.OrderErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// 켜진 content-service가 하나도 없는 상태. 이때는 RestClientException이 아닌 예외가 나서 따로 확인한다. DB는 쓰지 않는다.
@SpringBootTest(classes = {ContentClientConfig.class, ContentUnitReader.class}, webEnvironment = SpringBootTest.WebEnvironment.NONE, properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.http.serviceclient.content-service.base-url=lb://content-service"
})
@EnableAutoConfiguration(excludeName = {
        "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration",
        "org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration",
        "org.springframework.boot.flyway.autoconfigure.FlywayAutoConfiguration"
})
class ContentUnitReaderNoInstanceTest {

    @Autowired
    ContentUnitReader reader;

    @Test
    @DisplayName("켜진 content-service가 없으면 회차를 확인하지 못한 것으로 본다")
    void failsWithoutInstance() {
        assertThatThrownBy(() -> reader.findAll(List.of(TestIds.next())))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(OrderErrorCode.UNIT_LOOKUP_FAILED));
    }
}
