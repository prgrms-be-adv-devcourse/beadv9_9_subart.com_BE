package com.subart.content.music.domain;

import com.subart.common.error.BusinessException;
import com.subart.content.common.domain.ControlCharacters;
import com.subart.content.common.domain.VisibleCharacters;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(uniqueConstraints = @UniqueConstraint(
    name = "uq_music_artist_owner_name",
    columnNames = {"owner_creator_id", "name"}))
public class MusicArtist {

    // 한도는 여기에만 적는다. 요청 검증(@Size)과 컬럼 길이도 이 값을 쓴다.
    // 활동명의 한도를 바꾸면 DB의 컬럼도 새 마이그레이션으로 바꾼다. 빠뜨리면 MusicTextLengthIntegrityTest가 실패한다.
    public static final int MAX_NAME_LENGTH = 100;
    public static final int MAX_BIO_LENGTH = 1000;     // 초기값
    public static final int MAX_GENRES = 3;            // BR-M22. 초기값

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;                        // 저장할 때 DB가 매긴다

    @Column(name = "owner_creator_id", nullable = false, updatable = false)
    private Long ownerCreatorId;            // user-service creator.id

    @Column(nullable = false, length = MAX_NAME_LENGTH) // 같은 크리에이터가 다른 활동명으로 활동 가능
    private String name;

    @Column(columnDefinition = "text")
    private String bio;                     // 선택

    private String profileImageKey;         // 선택, S3 객체 키

    @ElementCollection // 컬렉션 속성 (Set)
    @CollectionTable(name = "music_artist_genre", // music_artist_genre 테이블 생성
        joinColumns = @JoinColumn(name = "artist_id")) // 하나의 아티스트가 여러개의 장르를 소유할 수 있음.
    @Column(name = "genre_id", nullable = false)
    @BatchSize(size = 100)
    private Set<Long> genreIds = new LinkedHashSet<>(); // MusicGenre.id의 목록. 순서가 없다

    @CreationTimestamp // 생성 시간 자동 설정
    @Column(nullable = false, updatable = false) // 업데이트 불가 (SQL에서 UPDATE 컬럼 제외)
    private Instant createdAt;

    @UpdateTimestamp // 수정 시간 자동 설정
    @Column(nullable = false)
    private Instant updatedAt;

    // 불변식을 어긴 것을 알리는 방법은 둘이다.
    // 요청으로 어길 수 있는 규칙(활동명, 장르 개수)은 BusinessException과 오류 코드로 알린다. 응답은 400이 된다.
    // 부르는 코드의 잘못(null, 요청 검증이 이미 막은 소개)은 IllegalArgumentException으로 알린다. 요청으로는 생기지 않는다.

    // 아티스트를 만든다. 소유 창작자는 만든 뒤에 바뀌지 않는다(바꾸는 메서드를 두지 않는다).
    public static MusicArtist create(Long ownerCreatorId, String name, String bio, List<Long> genreIds) {
        if (ownerCreatorId == null)
            throw new IllegalArgumentException("소유 창작자가 없음");

        MusicArtist artist = new MusicArtist();
        artist.ownerCreatorId = ownerCreatorId;
        artist.rename(name);
        artist.updateProfile(bio);
        artist.changeGenres(genreIds);
        return artist;
    }

    // 활동명을 바꾼다. 보이는 글자가 하나는 있어야 하고 100자를 넘을 수 없다. 줄바꿈과 탭이 아닌 제어 문자도 받지 않는다.
    // 공백뿐인 이름, 폭 없는 공백이나 한글 채움 문자처럼 보이지 않는 글자뿐인 이름을 받지 않는다.
    // 같은 창작자 안에서 겹치는지는 application이 저장소로 확인한다.
    public void rename(String name) {
        if (name == null || !VisibleCharacters.existIn(name) || name.length() > MAX_NAME_LENGTH || ControlCharacters.existIn(name))
            throw new BusinessException(MusicErrorCode.ARTIST_NAME_INVALID);
        this.name = name;
    }

    // 소개를 바꾼다. 1,000자를 넘거나 줄바꿈과 탭이 아닌 제어 문자가 있으면 받지 않는다. 프로필 이미지는 업로드 방식이 정해진 뒤에 받는다.
    public void updateProfile(String bio) {
        if (bio != null && (bio.length() > MAX_BIO_LENGTH || ControlCharacters.existIn(bio)))
            throw new IllegalArgumentException("소개가 너무 길거나 제어 문자가 들어 있음");
        this.bio = bio;
    }

    // 장르를 통째로 바꾼다. 비워 둘 수 있고, 최대 3개이며 같은 장르를 두 번 넣을 수 없다(BR-M22).
    // 고를 수 있는(활성) 장르인지는 application이 저장소로 확인한다.
    // 규칙에 맞지 않으면 아무것도 바꾸지 않는다.
    public void changeGenres(List<Long> genreIds) {
        if (genreIds == null || genreIds.stream().anyMatch(Objects::isNull))
            throw new IllegalArgumentException("장르 목록이 없거나 빈 값이 들어 있음");
        if (genreIds.size() > MAX_GENRES || Set.copyOf(genreIds).size() != genreIds.size())
            throw new BusinessException(MusicErrorCode.ARTIST_GENRE_LIMIT_EXCEEDED);
        this.genreIds.clear();
        this.genreIds.addAll(genreIds);
    }

    // 장르는 읽기 전용으로 내준다. 밖에서 넣고 빼면 개수와 중복 규칙을 지나치게 되므로 changeGenres로만 바꾼다.
    // 클래스의 @Getter가 만드는 getGenreIds()를 대신한다.
    public Set<Long> getGenreIds() {
        return Collections.unmodifiableSet(genreIds);
    }
}
