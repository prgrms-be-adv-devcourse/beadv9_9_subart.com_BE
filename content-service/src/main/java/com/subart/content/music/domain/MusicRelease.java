package com.subart.content.music.domain;

import com.subart.content.common.domain.StoredObject;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MusicRelease {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;                        // 저장할 때 DB가 매긴다

    @Column(nullable = false)
    private Long artistId;                  // 대표 아티스트. MusicArtist.id

    @Column(nullable = false, updatable = false)
    private Long ownerCreatorId;            // 수익 귀속 창작자. user-service creator.id

    @Column(nullable = false, length = 200)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MusicReleaseType releaseType;   // 릴리스 유형

    @Column
    private Long genreId;                   // 선택. 대표 장르 하나. MusicGenre.id

    @Column(columnDefinition = "text")
    private String description;             // 선택. 소개글

    @Embedded
    @AttributeOverride(name = "objectKey", column = @Column(name = "cover_object_key"))
    @AttributeOverride(name = "checksumSha256", column = @Column(name = "cover_checksum_sha256", length = 64))
    private StoredObject cover;             // 선택. 커버 아트. 키와 체크섬을 함께 채운다

    @Column(nullable = false)
    private boolean isExplicit;             // 릴리스 자체(커버·제목·소개)의 청소년 유해 표시

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MusicPublicationStatus status;  // 게시 상태

    @Column
    private Instant releaseAt;              // 발매 일시. 예약 발매면 있어야 한다

    @Column
    private Instant publishedAt;            // 실제 공개 시각

    @Version
    @Column(nullable = false)
    private long revision;                  // 낙관적 잠금. 트랙리스트 편집 충돌을 잡는다

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    // 트랙리스트. 통째로 교체하며, 목록에서 빠진 수록곡은 함께 지워진다
    @OneToMany(mappedBy = "release", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id.number.discNo, id.number.trackNo")
    private List<MusicReleaseTrack> tracks = new ArrayList<>();

    // 트랙리스트는 읽기 전용으로 내준다. 넣고 빼는 것은 릴리스의 메서드로만 한다.
    // 클래스의 @Getter가 만드는 getter를 대신한다.
    public List<MusicReleaseTrack> getTracks() {
        return Collections.unmodifiableList(tracks);
    }
}
