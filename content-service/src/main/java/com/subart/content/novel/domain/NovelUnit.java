package com.subart.content.novel.domain;

import com.subart.content.common.domain.StoredObject;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

// 회차. 공개, 대여, 환불의 단위다. 시리즈 안에 두지 않고 따로 읽고 고친다.
// 시즌과 원고 버전은 객체가 아니라 id로만 가리킨다.
// 무료인지는 회차가 판단하지 않는다. 시즌의 무료 범위에 episodeNo를 대 본다(NovelSeason).
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(uniqueConstraints = @UniqueConstraint(
    columnNames = {"season_id", "episode_no"}))
public class NovelUnit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;                        // 저장할 때 DB가 매긴다. 주문과 감상 기록이 가리킨다

    @Column(nullable = false)
    private Long seasonId;                  // 소속 시즌. NovelSeason.id

    @Column(nullable = false)
    private int episodeNo;                  // 회차 번호. 시즌마다 1부터 시작한다

    @Column(nullable = false, length = 200)
    private String title;                   // 회차 제목

    @Embedded
    @AttributeOverride(name = "objectKey", column = @Column(name = "thumbnail_object_key"))
    @AttributeOverride(name = "checksumSha256", column = @Column(name = "thumbnail_checksum_sha256", length = 64))
    private StoredObject thumbnail;         // 선택. 비어 있으면 작품 표지를 보여 준다

    @NotNull    // 저장하기 전에 검사한다. nullable = false만으로는 JPA가 막지 않고 DB까지 간다
    @Embedded
    private Money rentalPrice;              // 대여 가격. 비울 수 없다. 무료 회차는 0원이다. 컬럼은 rental_price_amount

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NovelPublicationStatus status;  // 게시 상태

    @Column
    private Long publishedVersionId;        // 독자가 읽는 버전. NovelUnitVersion.id. DRAFT일 때만 비어 있다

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

    // 지금 새로 대여할 수 있는지. 공개됐고, 무료가 아니고, 가격이 0원보다 큰 회차만 그렇다.
    // 무료 범위를 줄여 0원인 회차가 유료가 돼도 가격을 정하기 전에는 팔지 않는다. season은 이 회차가 속한 시즌이다.
    public boolean isRentable(NovelSeason season) {
        return status == NovelPublicationStatus.PUBLISHED && !season.isFree(episodeNo) && rentalPrice.isPositive();
    }
}
