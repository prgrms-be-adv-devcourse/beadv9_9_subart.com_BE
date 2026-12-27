package com.subart.content.music.domain;

import com.subart.common.error.BusinessException;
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
import java.util.UUID;
import java.util.regex.Pattern;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(uniqueConstraints = @UniqueConstraint(
    name = "uq_music_artist_owner_name",
    columnNames = {"owner_creator_id", "name"}))
public class MusicArtist extends AssignedIdEntity<UUID> {

    private static final int MAX_NAME_LENGTH = 100;
    private static final int MAX_GENRES = 3;     // BR-M22. 초기값

    // 화면에 보이는 글자 하나. 문자(L), 숫자(N), 문장부호(P), 기호(S)만 보이는 글자로 친다.
    // 공백, 제어 문자, 서식 문자(폭 없는 공백 U+200B 등), 결합 문자는 그것만으로는 보이지 않는다.
    // 문자나 기호로 분류되지만 빈칸으로 보이는 다섯 개는 뺀다. 한글 채움 문자 넷(U+115F, U+1160, U+3164, U+FFA0)과 점자 빈칸(U+2800)이다.
    private static final Pattern VISIBLE_CHARACTER =
        Pattern.compile("[\\p{L}\\p{N}\\p{P}\\p{S}&&[^\\x{115F}\\x{1160}\\x{3164}\\x{FFA0}\\x{2800}]]");

    @Id
    private UUID id;                        // 만들 때 UuidV7.generate()로 채운다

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

    // 불변식을 어긴 것을 알리는 방법은 둘이다.
    // 요청으로 어길 수 있는 규칙(활동명, 장르 개수)은 BusinessException과 오류 코드로 알린다. 응답은 400이 된다.
    // 부르는 코드의 잘못(null, NUL 문자가 든 소개)은 IllegalArgumentException으로 알린다. 요청으로는 생기지 않는다.

    // 아티스트를 만든다. 소유 창작자는 만든 뒤에 바뀌지 않는다(바꾸는 메서드를 두지 않는다).
    public static MusicArtist create(UUID ownerCreatorId, String name, String bio, List<MusicGenreCode> genres) {
        if (ownerCreatorId == null)
            throw new IllegalArgumentException("소유 창작자가 없음");

        MusicArtist artist = new MusicArtist();
        artist.id = UuidV7.generate();
        artist.ownerCreatorId = ownerCreatorId;
        artist.rename(name);
        artist.updateProfile(bio);
        artist.changeGenres(genres);
        return artist;
    }

    // 활동명을 바꾼다. 보이는 글자가 하나는 있어야 하고 100자를 넘을 수 없다. DB가 저장하지 못하는 NUL 문자(U+0000)도 받지 않는다.
    // 공백뿐인 이름, 폭 없는 공백이나 한글 채움 문자처럼 보이지 않는 글자뿐인 이름을 받지 않는다.
    // 같은 창작자 안에서 겹치는지는 application이 저장소로 확인한다.
    public void rename(String name) {
        if (name == null || !VISIBLE_CHARACTER.matcher(name).find() || name.length() > MAX_NAME_LENGTH || hasNul(name))
            throw new BusinessException(MusicErrorCode.ARTIST_NAME_INVALID);
        this.name = name;
    }

    // 소개를 바꾼다. NUL 문자(U+0000)가 있으면 받지 않는다. 프로필 이미지는 업로드 방식이 정해진 뒤에 받는다.
    public void updateProfile(String bio) {
        if (bio != null && hasNul(bio))
            throw new IllegalArgumentException("소개에 NUL 문자가 들어 있음");
        this.bio = bio;
    }

    // 장르를 통째로 바꾼다. 비워 둘 수 있고, 최대 3개이며 같은 장르를 두 번 넣을 수 없다(BR-M22).
    // 고를 수 있는(활성) 장르인지는 application이 저장소로 확인한다.
    // 규칙에 맞지 않으면 아무것도 바꾸지 않는다.
    public void changeGenres(List<MusicGenreCode> genres) {
        if (genres == null || genres.stream().anyMatch(Objects::isNull))
            throw new IllegalArgumentException("장르 목록이 없거나 빈 값이 들어 있음");
        if (genres.size() > MAX_GENRES || Set.copyOf(genres).size() != genres.size())
            throw new BusinessException(MusicErrorCode.ARTIST_GENRE_LIMIT_EXCEEDED);
        this.genres.clear();
        this.genres.addAll(genres);
    }

    // 장르는 읽기 전용으로 내준다. 밖에서 넣고 빼면 개수와 중복 규칙을 지나치게 되므로 changeGenres로만 바꾼다.
    // 클래스의 @Getter가 만드는 getGenres()를 대신한다.
    public Set<MusicGenreCode> getGenres() {
        return Collections.unmodifiableSet(genres);
    }

    // PostgreSQL의 문자열은 NUL(U+0000)을 담지 못한다. 막지 않으면 저장할 때 실패한다.
    private static boolean hasNul(String value) {
        return value.indexOf('\0') >= 0;
    }
}
