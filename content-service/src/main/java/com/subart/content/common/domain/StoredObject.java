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

    // 파일 키와 해시는 서버가 정한다. 그래서 어긋나면 요청이 아니라 부르는 코드의 잘못이다.
    public static StoredObject of(String objectKey, String checksumSha256) {
        if (objectKey == null || objectKey.isBlank())
            throw new IllegalArgumentException("파일 키가 없음");
        if (checksumSha256 == null || !checksumSha256.matches("[0-9a-f]{64}"))
            throw new IllegalArgumentException("SHA-256 해시의 형식이 아님");

        StoredObject object = new StoredObject();
        object.objectKey = objectKey;
        object.checksumSha256 = checksumSha256;
        return object;
    }
}
