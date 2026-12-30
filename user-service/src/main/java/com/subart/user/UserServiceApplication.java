package com.subart.user;

import com.subart.common.web.CommonWebAutoConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// 회원 API는 기존 ApiResponse 오류 형식을 유지한다.
@SpringBootApplication(exclude = CommonWebAutoConfiguration.class)
public class UserServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(UserServiceApplication.class, args);
    }
}
