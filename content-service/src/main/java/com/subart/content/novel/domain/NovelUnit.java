package com.subart.content.novel.domain;

import com.subart.content.common.domain.AssignedIdEntity;
import com.subart.content.common.domain.StoredObject;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

// 회차. 공개, 대여, 환불의 단위다. 시리즈 안에 두지 않고 따로 읽고 고친다.
// 시즌과 원고 버전은 객체가 아니라 id로만 가리킨다.
// 무료인지는 회차가 판단하지 않는다. 시즌의 무료 범위에 episodeNo를 대 본다(NovelSeason).
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(uniqueConstraints = @UniqueConstraint(
    columnNames = {"season_id", "episode_no"}))
public class NovelUnit extends AssignedIdEntity<UUID> {

    @Id
    private UUID id;                        // 만들 때 UuidV7.generate()로 채운다. 주문과 감상 기록이 가리킨다

    @Column(nullable = false)
    private UUID seasonId;                  // 소속 시즌. NovelSeason.id

    @Column(nullable = false)
    private int episodeNo;                  // 회차 번호. 시즌마다 1부터 시작한다

    @Column(nullable = false, length = 200)
    private String title;                   // 회차 제목

    @Embedded
    @AttributeOverride(name = "objectKey", column = @Column(name = "thumbnail_object_key"))
    @AttributeOverride(name = "checksumSha256", column = @Column(name = "thumbnail_checksum_sha256", length = 64))
    private StoredObject thumbnail;         // 선택. 비어 있으면 작품 표지를 보여 준다

    @Embedded
    private Money rentalPrice;              // 선택. 대여 가격. 비어 있으면 아직 정하지 않은 것이고 대여할 수 없다. 컬럼은 rental_price_amount

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NovelPublicationStatus status;  // 게시 상태

    @Column
    private UUID publishedVersionId;        // 독자가 읽는 버전. NovelUnitVersion.id. DRAFT일 때만 비어 있다

    @Column
    private Instant publishAt;              // 예약한 공개 시각. SCHEDULED면 필수

    @Column
    private Instant publishedAt;            // 처음 공개된 시각. 다시 공개해도 바뀌지 않는다

    @Column(nullable = false)
    private long eventSequence;             // 이 회차가 보낸 이벤트의 마지막 순번

    @Version
    @Column(nullable = false)
    private long revision;                  // 낙관적 잠금

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;
}
