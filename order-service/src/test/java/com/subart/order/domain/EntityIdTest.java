package com.subart.order.domain;

import com.subart.order.domain.cart.CartItem;
import com.subart.order.domain.entitlement.RentalEntitlement;
import com.subart.order.domain.order.Order;
import com.subart.order.domain.order.OrderItem;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.BeanUtils;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class EntityIdTest {

    @ParameterizedTest
    @ValueSource(classes = {CartItem.class, Order.class, OrderItem.class, RentalEntitlement.class})
    @DisplayName("객체를 만들면 식별자가 UUID v7로 채워진다")
    void assignsUuidV7OnCreation(Class<?> entityType) {
        UUID id = (UUID) ReflectionTestUtils.getField(BeanUtils.instantiateClass(entityType), "id");

        assertThat(id).isNotNull();
        assertThat(id.version()).isEqualTo(7);
    }
}
