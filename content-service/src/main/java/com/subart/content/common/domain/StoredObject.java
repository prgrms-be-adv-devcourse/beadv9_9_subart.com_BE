package com.subart.content.common.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

// 저장소에 둔 파일 하나. 컬럼 이름은 쓰는 쪽이 @AttributeOverride로 정한다(cover_*, source_*)
@Embeddable
@Getter
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StoredObject {

    @Column(name = "object_key")
    private String objectKey;               // 객체 키. 서버가 만든 경로

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "checksum_sha256", length = 64)
    private String checksumSha256;          // 파일 내용의 SHA-256. 16진수 64자
}
