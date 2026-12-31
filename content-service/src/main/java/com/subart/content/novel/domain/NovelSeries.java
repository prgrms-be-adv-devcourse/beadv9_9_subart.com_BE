package com.subart.content.novel.domain;

import com.subart.common.error.BusinessException;
import com.subart.content.common.domain.ControlCharacters;
import com.subart.content.common.domain.StoredObject;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.OptimisticLock;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

// 시리즈. 작품 하나다. 시즌과 태그를 안에 가진다(함께 읽고 함께 고친다).
// 회차는 여기에 두지 않는다. 회차(NovelUnit)가 시즌의 id를 가리킨다.
// 공개 여부는 따로 저장하지 않는다. 공개된 회차가 있으면 독자에게 보인다.
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class NovelSeries {

    public static final int MAX_DESCRIPTION_LENGTH = 2_000;     // 초기값. 요청 검증도 이 값을 쓴다
    public static final int MAX_TAGS = 10;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;                        // 저장할 때 DB가 매긴다

    @Column(nullable = false, updatable = false)
    private Long ownerCreatorId;            // 작품의 주인. user-service creator.id. 만든 뒤에 바뀌지 않는다

    @Column(nullable = false, length = NovelTitleRule.MAX_LENGTH)
    private String title;                   // 작품 제목

    @Column(columnDefinition = "text")
    private String description;             // 선택. 작품 소개

    @Column(nullable = false)
    private Long genreId;                   // 대표 장르 하나. NovelGenre.id. 다른 장르로 바꿀 수는 있어도 비울 수는 없다

    @Embedded
    @AttributeOverride(name = "objectKey", column = @Column(name = "cover_object_key"))
    @AttributeOverride(name = "checksumSha256", column = @Column(name = "cover_checksum_sha256", length = 64))
    private StoredObject cover;             // 선택. 표지 이미지. 비어 있으면 기본 이미지를 보여 준다(ND-24)

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NovelSerializationStatus serializationStatus;   // 연재 상태. 화면에 보여 주기만 한다

    @Column(nullable = false)
    private boolean isExplicit;             // 청소년 유해 표시

    @Version
    @Column(nullable = false)
    private long revision;                  // 낙관적 잠금

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    // 시즌. 시리즈를 저장하면 함께 저장되고, 목록에서 빠진 시즌은 함께 지워진다.
    // @OptimisticLock(excluded = false): 시즌을 더하거나 빼기만 해도 revision을 올린다
    // 시즌의 값만 고칠 때는 오르지 않으므로 markChanged()로 올린다
    @OneToMany(mappedBy = "series", cascade = CascadeType.ALL, orphanRemoval = true)
    @OptimisticLock(excluded = false)
    @OrderBy("seasonNo")
    private List<NovelSeason> seasons = new ArrayList<>();

    // 태그의 id 목록. 순서가 없다. 테이블은 novel_series_tag(series_id, tag_id)
    // 태그는 선택이다. 없으면 novel_series_tag에 행이 없고 tagIds는 빈 Set이다(null이 아니다)
    @ElementCollection
    @CollectionTable(name = "novel_series_tag", joinColumns = @JoinColumn(name = "series_id"))
    @Column(name = "tag_id", nullable = false)
    private Set<Long> tagIds = new LinkedHashSet<>();

    // 불변식을 어긴 것을 알리는 방법은 MusicTrack과 같다.
    // 요청으로 어길 수 있는 규칙은 BusinessException과 오류 코드로, 부르는 코드의 잘못(null 등)은 IllegalArgumentException으로 알린다.

    // 작품을 만든다. 1화까지 무료인 시즌 1이 함께 생긴다. 주인은 만든 뒤에 바뀌지 않는다(바꾸는 메서드를 두지 않는다).
    public static NovelSeries create(Long ownerCreatorId, NovelSeriesDetails details, List<Long> tagIds) {
        if (ownerCreatorId == null)
            throw new IllegalArgumentException("작품의 주인이 없음");

        NovelSeries series = new NovelSeries();
        series.ownerCreatorId = ownerCreatorId;
        series.updateInfo(details);
        series.changeTags(tagIds);
        series.addSeason(null);         // 시즌 1. 이름은 없다
        return series;
    }

    // 작품 정보를 바꾼다. 모두 검사한 뒤에 바꾸므로, 하나라도 어긋나면 아무것도 바뀌지 않는다.
    // 고를 수 있는(활성) 장르인지, 공개한 회차가 있는데 유해 표시를 켜는지(ND-21)는 application이 저장소로 확인한다.
    public void updateInfo(NovelSeriesDetails details) {
        if (details == null || details.genreId() == null || details.serializationStatus() == null)
            throw new IllegalArgumentException("작품 정보나 대표 장르, 연재 상태가 없음");
        if (!NovelTitleRule.isValid(details.title()))
            throw new BusinessException(NovelErrorCode.SERIES_TITLE_INVALID);
        checkDescription(details.description());

        this.title = details.title();
        this.description = details.description();
        this.genreId = details.genreId();
        this.serializationStatus = details.serializationStatus();
        this.isExplicit = details.explicit();
    }

    // 태그를 통째로 바꾼다. 빈 목록이면 모두 뗀다. 고를 수 있는(활성) 태그인지는 application이 저장소로 확인한다.
    public void changeTags(List<Long> tagIds) {
        if (tagIds == null || tagIds.stream().anyMatch(Objects::isNull))
            throw new IllegalArgumentException("태그 목록이 없거나 빈 값이 들어 있음");
        if (tagIds.size() > MAX_TAGS || Set.copyOf(tagIds).size() != tagIds.size())
            throw new BusinessException(NovelErrorCode.SERIES_TAG_INVALID);
        this.tagIds.clear();
        this.tagIds.addAll(tagIds);
    }

    // 표지를 올리거나 바꾼다. 표지는 선택이고 null이면 뗀다. 표지가 없는 작품은 기본 이미지로 보여 준다(ND-24).
    public void changeCover(StoredObject cover) {
        this.cover = cover;
    }

    // 다음 번호의 시즌을 더한다. 번호는 1부터 빈칸 없이 이어지고 시즌은 지우지 않는다. 이름은 선택이다(없으면 null).
    // 다음 번호는 시즌 목록을 가진 시리즈만 안다. 그래서 요청에서 받지 않고 여기서 정해 넘긴다. 나머지는 NovelSeason.create가 정한다.
    public NovelSeason addSeason(String title) {
        NovelSeason season = NovelSeason.create(this, seasons.size() + 1, title);
        seasons.add(season);
        return season;
    }

    // 시즌의 이름을 바꾼다. null이면 이름을 지운다.
    public void renameSeason(Long seasonId, String title) {
        findSeason(seasonId).rename(title);
        markChanged();
    }

    // 시즌의 무료 범위를 바꾼다. 규칙은 NovelSeason이 지킨다.
    public void changeFreeThroughEpisodeNo(Long seasonId, int freeThroughEpisodeNo) {
        findSeason(seasonId).changeFreeThroughEpisodeNo(freeThroughEpisodeNo);
        markChanged();
    }

    // 이 창작자의 작품인지. 회차를 고칠 때도 시리즈에 묻는다.
    public boolean isOwnedBy(Long creatorId) {
        return ownerCreatorId.equals(creatorId);
    }

    // 시즌과 태그는 읽기 전용으로 내준다. 넣고 빼는 것은 시리즈의 메서드로만 한다. 클래스의 @Getter가 만드는 getter를 대신한다.
    public List<NovelSeason> getSeasons() {
        return Collections.unmodifiableList(seasons);
    }

    public Set<Long> getTagIds() {
        return Collections.unmodifiableSet(tagIds);
    }

    private NovelSeason findSeason(Long seasonId) {
        for (NovelSeason season : seasons) {
            if (season.getId() != null && season.getId().equals(seasonId)) {
                return season;
            }
        }
        throw new IllegalArgumentException("이 작품의 시즌이 아님: " + seasonId);
    }

    // 시즌의 값만 바뀌면 novel_series 행은 그대로라 revision이 오르지 않는다. 그러면 두 탭에서 겹쳐 고쳐도 알아채지 못한다.
    // 시리즈의 수정 시각을 함께 바꿔 revision을 올린다. 저장되는 시각은 @UpdateTimestamp가 정한다.
    private void markChanged() {
        updatedAt = Instant.now();
    }

    private static void checkDescription(String description) {
        if (description != null && (description.length() > MAX_DESCRIPTION_LENGTH || ControlCharacters.existIn(description)))
            throw new BusinessException(NovelErrorCode.SERIES_DESCRIPTION_INVALID);
    }
}
