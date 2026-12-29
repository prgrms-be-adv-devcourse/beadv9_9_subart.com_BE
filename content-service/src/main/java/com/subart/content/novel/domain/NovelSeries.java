package com.subart.content.novel.domain;

import com.subart.content.common.domain.AssignedIdEntity;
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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

// 시리즈. 작품 하나다. 시즌과 태그를 안에 가진다(함께 읽고 함께 고친다).
// 회차는 여기에 두지 않는다. 회차(NovelUnit)가 시즌의 id를 가리킨다.
// 공개 여부는 따로 저장하지 않는다. 공개된 회차가 있으면 독자에게 보인다.
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class NovelSeries extends AssignedIdEntity<UUID> {

    @Id
    private UUID id;                        // 만들 때 UuidV7.generate()로 채운다

    @Column(nullable = false, updatable = false)
    private UUID ownerCreatorId;            // 작품의 주인. user-service creator.id. 만든 뒤에 바뀌지 않는다

    @Column(nullable = false, length = 200)
    private String title;                   // 작품 제목

    @Column(columnDefinition = "text")
    private String description;             // 선택. 작품 소개

    @Embedded
    private NovelGenreCode genre;           // 선택. 대표 장르 하나. 컬럼은 genre_code

    @Embedded
    @AttributeOverride(name = "objectKey", column = @Column(name = "cover_object_key"))
    @AttributeOverride(name = "checksumSha256", column = @Column(name = "cover_checksum_sha256", length = 64))
    private StoredObject cover;             // 선택. 표지 이미지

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
    // 시즌의 값만 고칠 때는 revision이 오르지 않는다. 그때 올리는 코드는 시즌을 고치는 기능에서 넣는다
    @OneToMany(mappedBy = "series", cascade = CascadeType.ALL, orphanRemoval = true)
    @OptimisticLock(excluded = false)
    @OrderBy("seasonNo")
    private List<NovelSeason> seasons = new ArrayList<>();

    // 태그. 식별자와 순서가 없는 값 목록이다. 테이블은 novel_series_tag(series_id, tag_code)
    // 태그는 선택이다. 없으면 novel_series_tag에 행이 없고 tags는 빈 Set이다(null이 아니다)
    @ElementCollection
    @CollectionTable(name = "novel_series_tag", joinColumns = @JoinColumn(name = "series_id"))
    private Set<NovelTagCode> tags = new LinkedHashSet<>();
}
