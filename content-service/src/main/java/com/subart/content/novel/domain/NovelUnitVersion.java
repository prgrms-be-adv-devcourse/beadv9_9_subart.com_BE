package com.subart.content.novel.domain;

import com.subart.content.common.domain.AiDisclosure;
import com.subart.content.common.domain.AssignedIdEntity;
import com.subart.content.common.domain.StoredObject;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.Immutable;

import java.time.Instant;
import java.util.UUID;

// 회차 버전. EPUB 원고의 개정본이다. 검사를 통과한 파일만 버전이 된다.
// 회차(NovelUnit) 안에 두지 않고 따로 저장한다. 계속 쌓이는 기록이고 회차와는 id로만 가리킨다.
@Entity
@Getter
@Immutable // 원고는 고치지 않고 새 버전을 더한다
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(uniqueConstraints = @UniqueConstraint(
    columnNames = {"unit_id", "version_no"}))
public class NovelUnitVersion extends AssignedIdEntity<UUID> {

    @Id
    private UUID id;                        // 만들 때 UuidV7.generate()로 채운다. 감상 세션과 이어보기 위치가 가리킨다

    @Column(nullable = false)
    private UUID unitId;                    // 소속 회차. NovelUnit.id

    @Column(nullable = false)
    private int versionNo;                  // 버전 번호. 회차 안에서 1부터 이어진다

    @Embedded
    @AttributeOverride(name = "objectKey", column = @Column(name = "source_object_key", nullable = false))
    @AttributeOverride(name = "checksumSha256", column = @Column(name = "source_checksum_sha256", nullable = false, length = 64))
    private StoredObject source;            // EPUB 원본 파일

    @Column(nullable = false)
    private long sourceSizeBytes;           // 파일 크기(바이트)

    @Column(nullable = false, length = 8)
    private String epubVersion;             // EPUB 규격 판. 파일에서 읽는다. 예: 3.0

    @Column(nullable = false, length = 20)
    private String inspectorVersion;        // 검사한 규칙의 판. 검사할 때 서버가 채운다

    @Column(nullable = false)
    private int characterCount;             // 서버가 EPUB에서 센 본문 글자 수(공백 포함)

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AiDisclosure aiDisclosure;      // 이 원고의 AI 창작물 표시

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;
}
