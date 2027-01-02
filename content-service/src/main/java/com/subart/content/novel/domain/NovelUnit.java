package com.subart.content.novel.domain;

import com.subart.common.error.BusinessException;
import com.subart.content.common.domain.StoredObject;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

// 회차. 공개, 대여, 환불의 단위다. 시리즈 안에 두지 않고 따로 읽고 고친다.
// 시즌과 원고 버전은 객체가 아니라 id로만 가리킨다.
// 무료인지는 회차가 판단하지 않는다. 시즌의 무료 범위에 episodeNo를 대 본다(NovelSeason).
//
// 상태는 아래 다섯 메서드로만 바뀐다. 칸은 부른 뒤의 상태이고, 빈칸은 거절한다(publishDue만 거절하지 않고 건너뛴다).
//   지금 상태    publish      schedule     unschedule   publishDue   hide
//   DRAFT        PUBLISHED    SCHEDULED
//   SCHEDULED    PUBLISHED    SCHEDULED    DRAFT        PUBLISHED
//   PUBLISHED    PUBLISHED                                           HIDDEN
//   HIDDEN       PUBLISHED
//   TAKEN_DOWN
// 다른 회차나 작품을 봐야 아는 규칙(앞 회차부터 차례로 공개, 유해 표시 작품의 공개 막기)은 application이 확인한다.
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(uniqueConstraints = @UniqueConstraint(
    columnNames = {"season_id", "episode_no"}))
public class NovelUnit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;                        // 저장할 때 DB가 매긴다. 주문과 감상 기록이 가리킨다

    @Column(nullable = false, updatable = false)
    private Long seasonId;                  // 소속 시즌. NovelSeason.id. 만든 뒤에 바뀌지 않는다

    @Column(nullable = false, updatable = false)
    private int episodeNo;                  // 회차 번호. 시즌마다 1부터 시작한다. 만든 뒤에 바뀌지 않는다

    @Column(nullable = false, length = NovelTitleRule.MAX_LENGTH)
    private String title;                   // 회차 제목

    @Embedded
    @AttributeOverride(name = "objectKey", column = @Column(name = "thumbnail_object_key"))
    @AttributeOverride(name = "checksumSha256", column = @Column(name = "thumbnail_checksum_sha256", length = 64))
    private StoredObject thumbnail;         // 선택. 비어 있으면 작품 표지를 보여 준다

    @NotNull    // 저장하기 전에 검사한다. nullable = false만으로는 JPA가 막지 않고 DB까지 간다
    @Embedded
    private Money rentalPrice;              // 대여 가격. 비울 수 없다. 무료 회차는 유료가 되면 받을 가격이다. 컬럼은 rental_price_amount

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NovelPublicationStatus status;  // 게시 상태

    @Column
    private Long publishedVersionId;        // 독자가 읽는 버전. NovelUnitVersion.id. DRAFT일 때만 비어 있다

    @Column
    private Instant scheduledAt;            // 마지막으로 예약한 공개 시각. 공개하거나 예약을 취소해도 지우지 않는다. SCHEDULED이면 반드시 있다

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

    // 회차를 만든다. 처음 상태는 DRAFT다. 원고는 나중에 버전으로 올린다.
    // 번호는 시즌의 마지막 번호 다음이다. application이 저장소에서 구해 넘긴다. 가격의 규칙은 Money가 지킨다.
    public static NovelUnit create(Long seasonId, int episodeNo, String title, Money rentalPrice) {
        if (seasonId == null || episodeNo < 1)
            throw new IllegalArgumentException("시즌이 없거나 회차 번호가 1보다 작음");

        NovelUnit unit = new NovelUnit();
        unit.seasonId = seasonId;
        unit.episodeNo = episodeNo;
        unit.status = NovelPublicationStatus.DRAFT;
        unit.rename(title);
        unit.changeRentalPrice(rentalPrice);
        return unit;
    }

    public void rename(String title) {
        if (!NovelTitleRule.isValid(title))
            throw new BusinessException(NovelErrorCode.UNIT_TITLE_INVALID);
        this.title = title;
    }

    // 대여 가격을 바꾼다. 다른 값으로 바꿀 수만 있고 지울 수 없다. 이미 만든 주문의 가격은 order-service가 복사해 두어 바뀌지 않는다.
    public void changeRentalPrice(Money rentalPrice) {
        if (rentalPrice == null)
            throw new IllegalArgumentException("대여 가격이 없음");
        this.rentalPrice = rentalPrice;
    }

    // 썸네일을 올리거나 바꾼다. 썸네일은 선택이고 null이면 뗀다. 썸네일이 없는 회차는 작품 표지로 보여 준다.
    public void changeThumbnail(StoredObject thumbnail) {
        this.thumbnail = thumbnail;
    }

    // 이 버전을 바로 공개한다. 공개된 회차의 버전을 바꾸거나, 예약한 회차를 앞당기거나, 내린 회차를 다시 공개할 때도 쓴다.
    // 관리자가 중단한 회차는 작가가 되살릴 수 없다.
    public void publish(NovelUnitVersion version, Instant now) {
        if (now == null)
            throw new IllegalArgumentException("시각이 없음");
        if (status == NovelPublicationStatus.TAKEN_DOWN)
            throw new BusinessException(NovelErrorCode.UNIT_NOT_PUBLISHABLE);
        checkOwnVersion(version);

        publishedVersionId = version.getId();
        open(now);
    }

    // 이 버전을 scheduledAt에 공개하도록 예약한다. 이미 예약했으면 시각과 버전을 새 값으로 바꾼다.
    // 한 번이라도 공개한 회차는 예약할 수 없다.
    public void schedule(NovelUnitVersion version, Instant scheduledAt, Instant now) {
        if (scheduledAt == null || now == null)
            throw new IllegalArgumentException("공개 시각이나 지금 시각이 없음");
        if (status != NovelPublicationStatus.DRAFT && status != NovelPublicationStatus.SCHEDULED)
            throw new BusinessException(NovelErrorCode.UNIT_NOT_PUBLISHABLE);
        checkOwnVersion(version);
        if (!scheduledAt.isAfter(now))
            throw new BusinessException(NovelErrorCode.SCHEDULED_AT_NOT_FUTURE);

        this.publishedVersionId = version.getId();
        this.scheduledAt = scheduledAt.truncatedTo(ChronoUnit.MICROS);
        this.status = NovelPublicationStatus.SCHEDULED;
    }

    // 예약을 취소하고 작성 중으로 돌아간다. 올린 원고 버전과 예약했던 시각(scheduledAt)은 남는다.
    public void unschedule() {
        if (status != NovelPublicationStatus.SCHEDULED)
            throw new BusinessException(NovelErrorCode.UNIT_NOT_SCHEDULED);
        publishedVersionId = null;
        status = NovelPublicationStatus.DRAFT;
    }

    // 예약한 시각이 됐으면 공개하고 true를 돌려준다. 예약 공개 작업이 부른다.
    // 작업이 읽은 뒤에 작가가 취소하거나 먼저 공개했을 수 있으므로, 공개할 것이 아니면 오류 없이 false다.
    // scheduledAt은 공개하거나 취소한 뒤에도 남으므로 예약 중인지는 반드시 status로 본다.
    public boolean publishDue(Instant now) {
        if (status != NovelPublicationStatus.SCHEDULED || scheduledAt.isAfter(now)) {
            return false;
        }
        open(now);
        return true;
    }

    // 공개한 회차를 내린다. 처음 공개한 시각과 공개했던 버전은 남긴다.
    // 대여 중이던 독자의 환불과 정산 제외는 이 뒤에 나가는 이벤트로 order-service가 시작한다(ND-09).
    public void hide() {
        if (status != NovelPublicationStatus.PUBLISHED)
            throw new BusinessException(NovelErrorCode.UNIT_NOT_PUBLISHED);
        status = NovelPublicationStatus.HIDDEN;
    }

    // 독자에게 본문을 보내도 되는지. 공개된 회차만 그렇다.
    // 작가가 내렸거나 관리자가 중단한 회차는 대여 기간이 남은 독자에게도 보내지 않는다(ND-09).
    public boolean isReadable() {
        return status == NovelPublicationStatus.PUBLISHED;
    }

    // 지금 새로 대여할 수 있는지. 공개됐고 무료가 아닌 회차만 그렇다. season은 이 회차가 속한 시즌이다.
    public boolean isRentable(NovelSeason season) {
        return status == NovelPublicationStatus.PUBLISHED && !season.isFree(episodeNo);
    }

    // 처음 공개한 시각은 한 번만 적는다. DB가 마이크로초까지만 저장하므로 잘라서 응답과 다시 읽은 값을 같게 한다.
    private void open(Instant now) {
        if (publishedAt == null) {
            publishedAt = now.truncatedTo(ChronoUnit.MICROS);
        }
        status = NovelPublicationStatus.PUBLISHED;
    }

    private void checkOwnVersion(NovelUnitVersion version) {
        if (version == null || version.getId() == null)
            throw new IllegalArgumentException("버전이 없거나 아직 저장하지 않음");
        if (!version.getUnitId().equals(id))
            throw new BusinessException(NovelErrorCode.UNIT_VERSION_NOT_FOUND);
    }
}
