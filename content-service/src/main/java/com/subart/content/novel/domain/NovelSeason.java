package com.subart.content.novel.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

// 시즌. 회차를 묶는 중간 계층이다. 시리즈(NovelSeries) 안에서만 만들고 고친다.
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

    @Column(length = 200)
    private String title;                   // 선택. 비어 있으면 화면이 시즌 번호로 보여 준다

    // 무료 범위의 규칙은 지금은 DB의 CHECK 둘이 지킨다. 값을 바꾸는 메서드의 검사는 시리즈 등록 기능에서 이 클래스에 넣는다.
    // 회차가 무료인지는 회차가 아니라 시즌에 묻는다(isFree). 무료면 이용권 없이 읽게 하는 판단은 본문 읽기 서비스가 한다(BR-N19).
    @Column(nullable = false)
    private int freeThroughEpisodeNo;       // 이 번호의 회차까지 무료. 시즌 1은 1 이상, 시즌 2부터는 0이면 무료 회차가 없다

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    // 이 시즌의 그 회차가 무료인지. 무료 범위의 마지막 회차까지 무료다.
    public boolean isFree(int episodeNo) {
        return episodeNo <= freeThroughEpisodeNo;
    }
}
