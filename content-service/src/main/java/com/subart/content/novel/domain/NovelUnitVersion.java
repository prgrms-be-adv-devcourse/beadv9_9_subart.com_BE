package com.subart.content.novel.domain;

import com.subart.content.common.domain.AiDisclosure;
import com.subart.content.common.domain.StoredObject;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.Immutable;

import java.time.Instant;

// 회차 버전. EPUB 원고의 개정본이다. 검사를 통과한 파일만 버전이 된다.
// 회차(NovelUnit) 안에 두지 않고 따로 저장한다. 계속 쌓이는 기록이고 회차와는 id로만 가리킨다.
@Entity
@Getter
@Immutable // 원고는 고치지 않고 새 버전을 더한다
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(uniqueConstraints = @UniqueConstraint(
    columnNames = {"unit_id", "version_no"}))
public class NovelUnitVersion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;                        // 저장할 때 DB가 매긴다. 감상 세션과 이어보기 위치가 가리킨다

    @Column(nullable = false)
    private Long unitId;                    // 소속 회차. NovelUnit.id

    @Column(nullable = false)
    private int versionNo;                  // 버전 번호. 회차 안에서 1부터 이어진다

    @Embedded
    @AttributeOverride(name = "objectKey", column = @Column(name = "source_object_key", nullable = false))
    @AttributeOverride(name = "checksumSha256", column = @Column(name = "source_checksum_sha256", nullable = false, length = 64))
    private StoredObject source;            // EPUB 원본 파일. 파일 키는 이 행의 id가 아니라 랜덤 문자열로 만든다(id는 저장해야 생긴다)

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

    // 검사를 통과한 원고로 새 버전을 만든다. 번호는 회차의 마지막 버전 다음이다. application이 저장소에서 구해 넘긴다.
    // 글자가 없는 원고처럼 작가가 고쳐야 하는 문제는 EPUB 검사가 먼저 거절한다. 그래서 여기서 어긋나는 것은 부르는 코드의 잘못이다.
    public static NovelUnitVersion create(Long unitId, int versionNo, InspectedEpub epub, AiDisclosure aiDisclosure) {
        if (unitId == null || versionNo < 1 || aiDisclosure == null)
            throw new IllegalArgumentException("회차나 AI 창작물 표시가 없거나 버전 번호가 1보다 작음");
        if (epub == null || epub.source() == null || epub.epubVersion() == null || epub.inspectorVersion() == null)
            throw new IllegalArgumentException("EPUB 파일이나 그 규격 판, 검사 판이 없음");
        if (epub.sizeBytes() < 1 || epub.characterCount() < 1)
            throw new IllegalArgumentException("파일 크기나 글자 수가 1보다 작음");

        NovelUnitVersion version = new NovelUnitVersion();
        version.unitId = unitId;
        version.versionNo = versionNo;
        version.source = epub.source();
        version.sourceSizeBytes = epub.sizeBytes();
        version.epubVersion = epub.epubVersion();
        version.inspectorVersion = epub.inspectorVersion();
        version.characterCount = epub.characterCount();
        version.aiDisclosure = aiDisclosure;
        return version;
    }

    // 같은 파일을 같은 AI 표시로 다시 올렸는지. 그러면 새 버전을 만들지 않는다.
    public boolean isSameManuscript(String checksumSha256, AiDisclosure aiDisclosure) {
        return source.getChecksumSha256().equals(checksumSha256) && this.aiDisclosure == aiDisclosure;
    }
}
