package com.subart.order.presentation;

import org.springframework.data.domain.Page;

import java.util.List;

// 쪽을 나누는 목록의 응답. page는 0부터 센다. 팀에서 정하기 전의 초안이다(Q12).
public record PageResponse<T>(List<T> items, int page, int size, long totalElements, int totalPages) {

    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(page.getContent(), page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }
}
