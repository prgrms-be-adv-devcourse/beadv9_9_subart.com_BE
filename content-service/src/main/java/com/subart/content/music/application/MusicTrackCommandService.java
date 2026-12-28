package com.subart.content.music.application;

import com.subart.common.error.BusinessException;
import com.subart.content.common.application.ContentErrorCode;
import com.subart.content.common.application.CreatorVerifier;
import com.subart.content.music.application.command.AddTrackPriceCommand;
import com.subart.content.music.application.command.CreateTrackCommand;
import com.subart.content.music.application.command.TrackCreditCommand;
import com.subart.content.music.application.command.UpdateTrackCommand;
import com.subart.content.music.application.info.MusicTrackInfo;
import com.subart.content.music.application.info.MusicTrackPriceInfo;
import com.subart.content.music.domain.Isrc;
import com.subart.content.music.domain.Money;
import com.subart.content.music.domain.MusicArtist;
import com.subart.content.music.domain.MusicArtistRepository;
import com.subart.content.music.domain.MusicErrorCode;
import com.subart.content.music.domain.MusicGenreCode;
import com.subart.content.music.domain.MusicGenreRepository;
import com.subart.content.music.domain.MusicTrack;
import com.subart.content.music.domain.MusicTrackCreditLine;
import com.subart.content.music.domain.MusicTrackDetails;
import com.subart.content.music.domain.MusicTrackPriceVersion;
import com.subart.content.music.domain.MusicTrackRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

// 트랙 등록과 수정(F-M04), 가격 추가(F-M06).
@Service
public class MusicTrackCommandService {

    private final MusicTrackRepository tracks;
    private final MusicArtistRepository artists;
    private final MusicGenreRepository genres;
    private final CreatorVerifier creators;
    private final PricePolicyProvider pricePolicies;

    public MusicTrackCommandService(MusicTrackRepository tracks, MusicArtistRepository artists, MusicGenreRepository genres,
                                    CreatorVerifier creators, PricePolicyProvider pricePolicies) {
        this.tracks = tracks;
        this.artists = artists;
        this.genres = genres;
        this.creators = creators;
        this.pricePolicies = pricePolicies;
    }

    // 요청한 창작자의 트랙을 만든다. 가격은 만든 뒤에 addPrice로 정한다.
    @Transactional
    public MusicTrackInfo create(CreateTrackCommand command) {
        if (!creators.isCreator(command.ownerCreatorId())) {
            throw new BusinessException(ContentErrorCode.CREATOR_REQUIRED);
        }
        checkPrimaryArtist(command.primaryArtistId(), command.ownerCreatorId());

        MusicTrackDetails details = new MusicTrackDetails(
            command.title(),
            usableIsrc(command.isrc(), null),
            emptyToNull(command.language()),
            selectableGenre(command.genreCode(), null),
            emptyToNull(command.lyrics()),
            command.inst(),
            command.explicit(),
            command.aiDisclosure());
        List<MusicTrackCreditLine> credits = creditLines(command.credits());

        MusicTrack track = MusicTrack.create(command.ownerCreatorId(), command.primaryArtistId(), details, credits);
        tracks.save(track);
        return MusicTrackInfo.from(track);
    }

    // 트랙 정보와 크레딧을 고친다. 보내지 않은(null) 항목은 지금 값을 그대로 둔다.
    // ISRC, 언어, 장르, 가사는 빈 문자열을 보내면 지운다. 크레딧은 보내면 전체를 바꾼다.
    @Transactional
    public MusicTrackInfo update(UpdateTrackCommand command) {
        MusicTrack track = trackToEdit(command.trackId(), command.requesterCreatorId());

        // 저장소를 읽는 확인을 먼저 끝낸다. 바꾼 뒤에 읽으면 바뀐 값이 그 조회보다 먼저 DB로 나갈 수 있다(자동 flush).
        MusicTrackDetails details = new MusicTrackDetails(
            command.title() == null ? track.getTitle() : command.title(),
            command.isrc() == null ? track.getIsrc() : usableIsrc(command.isrc(), track.getIsrc()),
            command.language() == null ? track.getLanguage() : emptyToNull(command.language()),
            command.genreCode() == null ? track.getGenre() : selectableGenre(command.genreCode(), track.getGenre()),
            command.lyrics() == null ? track.getLyrics() : emptyToNull(command.lyrics()),
            command.inst() == null ? track.isInst() : command.inst(),
            command.explicit() == null ? track.isExplicit() : command.explicit(),
            command.aiDisclosure() == null ? track.getAiDisclosure() : command.aiDisclosure());
        List<MusicTrackCreditLine> credits = command.credits() == null ? null : creditLines(command.credits());

        track.updateInfo(details);
        if (credits != null) {
            track.replaceCredits(credits);
        }
        tracks.save(track);
        return MusicTrackInfo.from(track);
    }

    // 가격 버전을 더하고 현재 가격을 옮긴다. 시행 시각은 이 요청을 처리한 시각이다.
    // 지금과 같은 금액이면 더하지 않고 현재 버전을 돌려준다. 새로 더했는지는 결과의 added로 알린다.
    @Transactional
    public MusicTrackPriceInfo addPrice(AddTrackPriceCommand command) {
        MusicTrack track = trackToEdit(command.trackId(), command.requesterCreatorId());
        UUID before = track.getCurrentPriceVersionId();

        Money price = Money.trackPrice(command.amount());
        MusicTrackPriceVersion current = track.addPrice(price, pricePolicies.currentVersionId(), Instant.now());
        tracks.save(track);
        return MusicTrackPriceInfo.from(current, !current.getId().equals(before));
    }

    // 고칠 트랙을 읽는다. 트랙을 바꾸는 요청은 모두 여기를 먼저 지난다.
    // 음원을 처리하는 동안 트랙을 잠그는 확인도 음원 업로드 단계에서 여기에 더한다. 트랙을 읽은 뒤에 확인해야 틈이 없다.
    private MusicTrack trackToEdit(UUID trackId, UUID requesterCreatorId) {
        MusicTrack track = tracks.findById(trackId)
            .orElseThrow(() -> new BusinessException(MusicErrorCode.TRACK_NOT_FOUND));
        if (!track.getOwnerCreatorId().equals(requesterCreatorId)) {
            throw new BusinessException(MusicErrorCode.TRACK_NOT_OWNED);
        }
        return track;
    }

    // 대표 아티스트는 있어야 하고 요청한 창작자의 것이어야 한다.
    private void checkPrimaryArtist(UUID artistId, UUID ownerCreatorId) {
        MusicArtist artist = artists.findById(artistId)
            .orElseThrow(() -> new BusinessException(MusicErrorCode.ARTIST_NOT_FOUND));
        if (!artist.getOwnerCreatorId().equals(ownerCreatorId)) {
            throw new BusinessException(MusicErrorCode.ARTIST_NOT_OWNED);
        }
    }

    // 보낸 ISRC를 값 객체로 바꾼다. 비어 있으면 null이다. 다른 트랙이 쓰고 있으면 ISRC_DUPLICATED.
    // 이 트랙이 이미 쓰는 ISRC(current)를 다시 보낸 것은 겹친 것이 아니다.
    private Isrc usableIsrc(String sent, Isrc current) {
        if (sent == null || sent.isEmpty()) {
            return null;
        }
        Isrc isrc = new Isrc(sent);
        if (!isrc.equals(current) && tracks.existsByIsrc(isrc)) {
            throw new BusinessException(MusicErrorCode.ISRC_DUPLICATED);
        }
        return isrc;
    }

    // 보낸 장르 코드를 값 객체로 바꾼다. 비어 있으면 null이다. 새로 고르는 장르는 활성 코드여야 한다(BR-M22).
    // 이미 붙어 있는 장르(current)는 그 뒤에 꺼졌더라도 그대로 둘 수 있다.
    private MusicGenreCode selectableGenre(String sent, MusicGenreCode current) {
        if (sent == null || sent.isEmpty()) {
            return null;
        }
        MusicGenreCode genre = new MusicGenreCode(sent);
        if (!genre.equals(current) && genres.findActiveByCodes(List.of(sent)).isEmpty()) {
            throw new BusinessException(MusicErrorCode.GENRE_NOT_SELECTABLE, "고를 수 없는 장르입니다: " + sent);
        }
        return genre;
    }

    // 크레딧을 domain이 받는 모양으로 바꾼다. 가리키는 아티스트가 모두 있어야 한다. 남의 아티스트여도 된다(피처링).
    private List<MusicTrackCreditLine> creditLines(List<TrackCreditCommand> credits) {
        Set<UUID> artistIds = new HashSet<>();
        for (TrackCreditCommand credit : credits) {
            if (credit.artistId() != null) {
                artistIds.add(credit.artistId());
            }
        }
        if (!artistIds.isEmpty() && !artists.existAll(artistIds)) {
            throw new BusinessException(MusicErrorCode.TRACK_CREDIT_ARTIST_NOT_FOUND);
        }
        return credits.stream()
            .map(credit -> new MusicTrackCreditLine(credit.role(), credit.displayName(), credit.artistId()))
            .toList();
    }

    private static String emptyToNull(String sent) {
        return sent == null || sent.isEmpty() ? null : sent;
    }
}
