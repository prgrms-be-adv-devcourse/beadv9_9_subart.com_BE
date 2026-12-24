package com.subart.content.music.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(uniqueConstraints = @UniqueConstraint(
    name = "uq_music_artist_owner_name",
    columnNames = {"owner_creator_id", "name"}))
public class MusicArtist {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(name = "owner_creator_id", nullable = false, updatable = false)
    private UUID ownerCreatorId;            // user-service creators.id

    @Column(nullable = false, length = 100) // 같은 크리에이터가 다른 활동명으로 활동 가능
    private String name;

    @Column(columnDefinition = "text")
    private String bio;                     // 선택

    private String profileImageKey;         // 선택, S3 객체 키

    @ElementCollection // 컬렉션 속성 (Set)
    @CollectionTable(name = "music_artist_genre", // music_artist_genre 테이블 생성
        joinColumns = @JoinColumn(name = "artist_id")) // 하나의 아티스트가 여러개의 장르를 소유할 수 있음.
    @BatchSize(size = 100)
    private Set<MusicGenreCode> genres = new LinkedHashSet<>();

    @CreationTimestamp // 생성 시간 자동 설정
    @Column(nullable = false, updatable = false) // 업데이트 불가 (SQL에서 UPDATE 컬럼 제외)
    private Instant createdAt;

    @UpdateTimestamp // 수정 시간 자동 설정
    @Column(nullable = false)
    private Instant updatedAt;
}
