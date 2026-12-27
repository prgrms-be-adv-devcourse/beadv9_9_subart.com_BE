package com.subart.order;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.AutoConfigurationPackage;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// 결제(com.subart.payment)는 이 클래스의 패키지 밖이라 스캔 범위를 직접 적는다.
// scanBasePackages는 빈만 찾는다. 엔터티와 JPA 저장소는 AutoConfigurationPackage의 범위에서 찾는다.
@SpringBootApplication(scanBasePackages = {"com.subart.order", "com.subart.payment"})
@AutoConfigurationPackage(basePackages = {"com.subart.order", "com.subart.payment"})
public class OrderServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(OrderServiceApplication.class, args);
    }
}
