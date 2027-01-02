package com.subart.content.novel.domain;

import com.subart.common.error.BusinessException;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

// 시즌. 회차를 묶는 중간 계층이다. 시리즈(NovelSeries) 안에서만 만들고 고친다.
// 값을 바꾸는 메서드는 패키지 밖에서 부를 수 없다. NovelSeries를 거쳐야 시리즈의 revision도 함께 오른다.
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(uniqueConstraints = @UniqueConstraint(
    columnNames = {"series_id", "season_no"}))
public class NovelSeason {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;                        // 저장할 때 DB가 매긴다. 회차가 이 값을 가리킨다

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "series_id", nullable = false, updatable = false)
    private NovelSeries series;             // 소속 시리즈

    @Column(nullable = false)
    private int seasonNo;                   // 시즌 번호. 시리즈 안에서 1부터 이어진다

    @Column(length = NovelTitleRule.MAX_LENGTH)
    private String title;                   // 선택. 비어 있으면 화면이 시즌 번호로 보여 준다

    // 회차가 무료인지는 회차가 아니라 시즌에 묻는다(isFree). 무료면 이용권 없이 읽게 하는 판단은 본문 읽기 서비스가 한다(BR-N19).
    @Column(nullable = false)
    private int freeThroughEpisodeNo;       // 이 번호의 회차까지 무료. 시즌 1은 1 이상, 시즌 2부터는 0이면 무료 회차가 없다

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    // 시즌을 만든다. NovelSeries.addSeason에서만 부른다.
    // 시즌 1은 1화까지 무료로 시작하고, 시즌 2부터는 무료 회차 없이 시작한다.
    static NovelSeason create(NovelSeries series, int seasonNo, String title) {
        NovelSeason season = new NovelSeason();
        season.series = series;
        season.seasonNo = seasonNo;
        season.rename(title);
        season.freeThroughEpisodeNo = season.minFreeThroughEpisodeNo();
        return season;
    }

    // 이름을 바꾼다. null이면 이름을 지운다.
    void rename(String title) {
        if (title != null && !NovelTitleRule.isValid(title))
            throw new BusinessException(NovelErrorCode.SEASON_TITLE_INVALID);
        this.title = title;
    }

    // 몇 화까지 무료인지 바꾼다. 시즌 1의 1화는 언제나 무료라서 시즌 1은 1 이상이다. 그 밖의 시즌은 0이면 무료 회차가 없다.
    // 아직 없는 회차의 번호도 받는다. 앞으로 올릴 회차까지 미리 정할 수 있다.
    void changeFreeThroughEpisodeNo(int freeThroughEpisodeNo) {
        if (freeThroughEpisodeNo < minFreeThroughEpisodeNo())
            throw new BusinessException(NovelErrorCode.FREE_RANGE_INVALID);
        this.freeThroughEpisodeNo = freeThroughEpisodeNo;
    }

    // 무료 범위로 정할 수 있는 가장 작은 값. 시즌을 만들 때의 처음 값이기도 하다.
    private int minFreeThroughEpisodeNo() {
        return seasonNo == 1 ? 1 : 0;
    }

    // 이 시즌의 그 회차가 무료인지. 무료 범위의 마지막 회차까지 무료다.
    public boolean isFree(int episodeNo) {
        return episodeNo <= freeThroughEpisodeNo;
    }
}
