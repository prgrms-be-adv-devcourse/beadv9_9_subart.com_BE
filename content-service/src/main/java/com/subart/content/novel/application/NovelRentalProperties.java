package com.subart.content.novel.application;

import jakarta.validation.constraints.NotNull;
import org.hibernate.validator.constraints.time.DurationMin;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

// 소설 대여 설정. 값은 config-server의 config-repo/content-service.yml(content.novel)에 있다.
// 코드에 기본값을 두지 않는다. 값이 없거나 1초보다 짧으면 서버가 시작하지 않는다.
@Validated
@ConfigurationProperties("content.novel")
public record NovelRentalProperties(
    @NotNull @DurationMin(seconds = 1) Duration rentalDuration     // 대여 시간. 모든 회차가 같다
) {
}
