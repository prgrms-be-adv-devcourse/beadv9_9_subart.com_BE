package com.subart.content.music.domain;

import com.subart.common.error.BusinessException;
import com.subart.content.common.domain.AiDisclosure;
import com.subart.content.common.domain.ControlCharacters;
import com.subart.content.common.domain.VisibleCharacters;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.OptimisticLock;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MusicTrack {

    public static final String LANGUAGE_FORMAT = "[A-Za-z]{2,3}(-[A-Za-z0-9]{2,8}){0,2}";    // ko, en-US. 요청 검증도 이 형식을 쓴다

    // 한도는 여기에만 적는다. 요청 검증(@Size)과 컬럼 길이도 이 값을 쓴다.
    // 길이의 한도를 바꾸면 DB의 컬럼과 CHECK도 새 마이그레이션으로 바꾼다. 빠뜨리면 MusicTextLengthIntegrityTest가 실패한다.
    public static final int MAX_TITLE_LENGTH = 200;
    public static final int MAX_LANGUAGE_LENGTH = 8;
    public static final int MAX_LYRICS_LENGTH = 20_000;
    public static final int MAX_CREDITS = 50;                   // 초기값
    public static final int MAX_CREDIT_NAME_LENGTH = 100;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;                        // 저장할 때 DB가 매긴다

    @Column(nullable = false, updatable = false)
    private Long ownerCreatorId;            // 수익 귀속 창작자. user-service creator.id

    @Column(nullable = false)
    private Long primaryArtistId;           // 대표 아티스트. MusicArtist.id

    @Column(nullable = false, length = MAX_TITLE_LENGTH)
    private String title;

    @Embedded
    private Isrc isrc;                      // 선택. 국제 표준 녹음 코드. 컬럼은 isrc

    @Column(length = MAX_LANGUAGE_LENGTH)
    private String language;                // 선택. BCP-47 언어 태그. 연주곡은 비워 둔다

    @Column(nullable = false)
    private Long genreId;                   // 대표 장르 하나. MusicGenre.id. 다른 장르로 바꿀 수는 있어도 비울 수는 없다

    @Column(columnDefinition = "text")
    private String lyrics;                  // 선택. 가사

    @Column(nullable = false)
    private boolean isInst;                 // 연주곡 표시. 연주곡에는 가사와 가사 언어가 없다

    @Column(nullable = false)
    private boolean isExplicit;             // 청소년 유해 표시

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AiDisclosure aiDisclosure;      // AI 창작물 표시

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MusicPublicationStatus status;  // 게시 상태

    @Column
    private Long currentAudioVersionId;     // 현재 재생에 쓰는 음원 버전. 공개 전에는 비어 있을 수 있음

    // 현재 판매 가격. 아래 priceVersions 가운데 하나다. 공개 전에는 비어 있을 수 있음.
    // id가 아니라 객체로 가리킨다. 새 가격은 저장해야 id가 생기므로, 저장할 때 Hibernate가 id를 읽어 넣게 한다
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "current_price_version_id")
    private MusicTrackPriceVersion currentPriceVersion;

    @Column
    private Instant publishedAt;            // 처음 공개된 시각

    @Version
    @Column(nullable = false)
    private long revision;                  // 낙관적 잠금

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    // 크레딧. 통째로 교체하며, 목록에서 빠진 크레딧은 함께 지워진다.
    // @OptimisticLock(excluded = false): 크레딧만 바뀌어도 revision을 올린다. 없으면 겹친 두 수정이 모두 성공해 섞인다
    @OneToMany(mappedBy = "track", cascade = CascadeType.ALL, orphanRemoval = true)
    @OptimisticLock(excluded = false)
    @OrderBy("sortOrder")
    private List<MusicTrackCredit> credits = new ArrayList<>();

    // 가격 버전. 추가만 하고 지우지 않는다. 주문 항목이 참조한다
    @OneToMany(mappedBy = "track", cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    private List<MusicTrackPriceVersion> priceVersions = new ArrayList<>();

    // 불변식을 어긴 것을 알리는 방법은 MusicArtist와 같다.
    // 요청으로 어길 수 있는 규칙은 BusinessException과 오류 코드로, 부르는 코드의 잘못(null, 요청 검증이 이미 막은 것)은 IllegalArgumentException으로 알린다.

    // 트랙을 만든다. 처음 상태는 DRAFT다. 소유 창작자는 만든 뒤에 바뀌지 않는다(바꾸는 메서드를 두지 않는다).
    // 대표 아티스트가 요청한 창작자의 것인지는 application이 저장소로 확인한다.
    public static MusicTrack create(Long ownerCreatorId, Long primaryArtistId, MusicTrackDetails details, List<MusicTrackCreditLine> credits) {
        if (ownerCreatorId == null || primaryArtistId == null)
            throw new IllegalArgumentException("소유 창작자나 대표 아티스트가 없음");

        MusicTrack track = new MusicTrack();
        track.ownerCreatorId = ownerCreatorId;
        track.primaryArtistId = primaryArtistId;
        track.status = MusicPublicationStatus.DRAFT;
        track.updateInfo(details);
        track.replaceCredits(credits);
        return track;
    }

    // 트랙 정보를 바꾼다. 모두 검사한 뒤에 바꾸므로, 하나라도 어긋나면 아무것도 바뀌지 않는다.
    // ISRC가 겹치는지와 고를 수 있는 장르인지는 application이 저장소로 확인한다.
    public void updateInfo(MusicTrackDetails details) {
        if (details == null || details.genreId() == null || details.aiDisclosure() == null)
            throw new IllegalArgumentException("트랙 정보나 장르, AI 창작물 표시가 없음");
        checkTitle(details.title());
        checkLanguage(details.language());
        checkLyrics(details.lyrics());
        checkInst(details);

        this.title = details.title();
        this.isrc = details.isrc();
        this.language = details.language();
        this.genreId = details.genreId();
        this.lyrics = details.lyrics();
        this.isInst = details.inst();
        this.isExplicit = details.explicit();
        this.aiDisclosure = details.aiDisclosure();
    }

    // 크레딧 전체를 이 목록으로 바꾼다. 목록의 순서가 표기 순서다. 빈 목록이면 모두 지운다.
    // 역할과 표기 이름이 같은 크레딧은 지우지 않고 남겨서 고친다.
    // 지우고 다시 넣으면 Hibernate가 INSERT를 DELETE보다 먼저 보내서 DB의 유일 조건에 걸린다.
    public void replaceCredits(List<MusicTrackCreditLine> lines) {
        checkCredits(lines);

        List<MusicTrackCredit> replaced = new ArrayList<>();
        for (MusicTrackCreditLine line : lines) {
            int sortOrder = replaced.size();
            MusicTrackCredit credit = findCredit(line);
            if (credit == null) {
                credit = new MusicTrackCredit(this, line, sortOrder);
            } else {
                credit.change(line.artistId(), sortOrder);
            }
            replaced.add(credit);
        }
        // 비웠다가 다시 채워야 순서나 아티스트만 바뀌어도 Hibernate가 목록이 바뀐 것으로 보고 revision을 올린다
        credits.clear();
        credits.addAll(replaced);
    }

    // 새 가격 버전을 더하고 현재 가격을 그것으로 옮긴다. 있던 버전은 고치지 않는다. 금액의 규칙은 Money가 지킨다.
    // 지금과 같은 금액과 정책이면 더하지 않고 현재 버전을 돌려준다. 같은 요청을 다시 보내도 버전이 늘지 않는다.
    public MusicTrackPriceVersion addPrice(Money price, Long policyVersionId, Instant now) {
        if (price == null || policyVersionId == null || now == null)
            throw new IllegalArgumentException("가격이나 가격 정책 버전, 시각이 없음");

        Optional<MusicTrackPriceVersion> current = currentPrice();
        if (current.isPresent() && current.get().isSame(price, policyVersionId)) {
            return current.get();
        }
        MusicTrackPriceVersion added = new MusicTrackPriceVersion(this, price, policyVersionId, nextEffectiveAt(now));
        priceVersions.add(added);
        currentPriceVersion = added;
        return added;
    }

    // 현재 가격. 아직 정하지 않았으면 비어 있다. 시행 시각이 아니라 currentPriceVersion이 정한다.
    public Optional<MusicTrackPriceVersion> currentPrice() {
        return Optional.ofNullable(currentPriceVersion);
    }

    // 현재 가격 버전의 id. 가격을 정하지 않았거나 아직 저장하지 않았으면 null이다.
    public Long getCurrentPriceVersionId() {
        return currentPriceVersion == null ? null : currentPriceVersion.getId();
    }

    // 공개된 트랙은 누구나 볼 수 있다. 그 밖의 상태는 소유 창작자만 본다. 비회원이면 null을 넘긴다.
    public boolean isVisibleTo(Long requesterCreatorId) {
        return status == MusicPublicationStatus.PUBLISHED || ownerCreatorId.equals(requesterCreatorId);
    }

    // 크레딧과 가격 버전은 읽기 전용으로 내준다. 넣고 빼는 것은 트랙의 메서드로만 한다.
    // 클래스의 @Getter가 만드는 getter를 대신한다.
    public List<MusicTrackCredit> getCredits() {
        return Collections.unmodifiableList(credits); // unmodifiableList(): 변경 불가 뷰. 복사본이 아니라 같은 목록을 읽기 전용으로 감싼 것
    }

    public List<MusicTrackPriceVersion> getPriceVersions() {
        return Collections.unmodifiableList(priceVersions); // 동일
    }

    private static void checkTitle(String title) {
        if (title == null || !VisibleCharacters.existIn(title) || title.length() > MAX_TITLE_LENGTH || ControlCharacters.existIn(title))
            throw new BusinessException(MusicErrorCode.TRACK_TITLE_INVALID);
    }

    private static void checkLanguage(String language) {
        if (language != null && (language.length() > MAX_LANGUAGE_LENGTH || !language.matches(LANGUAGE_FORMAT)))
            throw new IllegalArgumentException("언어 태그의 형식이 아님");
    }

    private static void checkLyrics(String lyrics) {
        if (lyrics != null && (lyrics.length() > MAX_LYRICS_LENGTH || ControlCharacters.existIn(lyrics)))
            throw new BusinessException(MusicErrorCode.TRACK_LYRICS_INVALID);
    }

    // 연주곡인데 가사나 가사 언어가 있으면 어느 쪽이 맞는지 알 수 없다. 가사를 몰래 지우지 않고 거절한다.
    // 반대로 연주곡이 아닌데 가사가 없는 것은 괜찮다. 가사는 선택이다.
    private static void checkInst(MusicTrackDetails details) {
        if (details.inst() && (details.lyrics() != null || details.language() != null))
            throw new BusinessException(MusicErrorCode.TRACK_INST_LYRICS_NOT_ALLOWED);
    }

    private static void checkCredits(List<MusicTrackCreditLine> lines) {
        if (lines == null)
            throw new IllegalArgumentException("크레딧 목록이 없음");
        if (lines.size() > MAX_CREDITS)
            throw new BusinessException(MusicErrorCode.TRACK_CREDIT_INVALID);

        Set<String> seen = new HashSet<>();
        for (MusicTrackCreditLine line : lines) {
            if (line == null || line.role() == null)
                throw new IllegalArgumentException("크레딧이나 역할이 없음");
            String name = line.displayName();
            if (name == null || !VisibleCharacters.existIn(name) || name.length() > MAX_CREDIT_NAME_LENGTH || ControlCharacters.existIn(name))
                throw new BusinessException(MusicErrorCode.TRACK_CREDIT_INVALID);
            if (!seen.add(line.role() + " " + name))        // add는 이미 들어 있으면 false를 돌려준다
                throw new BusinessException(MusicErrorCode.TRACK_CREDIT_INVALID);
        }
    }

    private MusicTrackCredit findCredit(MusicTrackCreditLine line) {
        for (MusicTrackCredit credit : credits) {
            if (credit.isFor(line)) {
                return credit;
            }
        }
        return null;
    }

    // 시행 시각을 정한다. DB가 마이크로초까지만 저장하므로 먼저 자른다. 자르지 않으면 응답과 다시 읽은 값이 다르다.
    // 앞 버전보다 늦어야 한다. 서버의 시계가 뒤로 갔으면 가장 늦은 버전보다 1마이크로초 뒤로 맞춘다.
    private Instant nextEffectiveAt(Instant now) {
        Instant effectiveAt = now.truncatedTo(ChronoUnit.MICROS);
        for (MusicTrackPriceVersion version : priceVersions) {
            if (!version.getEffectiveAt().isBefore(effectiveAt)) {
                effectiveAt = version.getEffectiveAt().plus(1, ChronoUnit.MICROS);
            }
        }
        return effectiveAt;
    }
}
