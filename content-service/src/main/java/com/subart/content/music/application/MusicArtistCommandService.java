package com.subart.content.music.application;

import com.subart.common.error.BusinessException;
import com.subart.content.common.application.ContentErrorCode;
import com.subart.content.common.application.CreatorVerifier;
import com.subart.content.music.application.command.CreateArtistCommand;
import com.subart.content.music.application.command.UpdateArtistCommand;
import com.subart.content.music.application.info.MusicArtistInfo;
import com.subart.content.music.domain.MusicArtist;
import com.subart.content.music.domain.MusicArtistRepository;
import com.subart.content.music.domain.MusicErrorCode;
import com.subart.content.music.domain.MusicGenre;
import com.subart.content.music.domain.MusicGenreCode;
import com.subart.content.music.domain.MusicGenreRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

// 아티스트 등록과 수정(F-M01).
@Service
public class MusicArtistCommandService {

    private final MusicArtistRepository artists;
    private final MusicGenreRepository genres;
    private final CreatorVerifier creators;

    public MusicArtistCommandService(MusicArtistRepository artists, MusicGenreRepository genres, CreatorVerifier creators) {
        this.artists = artists;
        this.genres = genres;
        this.creators = creators;
    }

    // 요청한 창작자의 아티스트를 만든다.
    // 확인하는 순서: 창작자인지 → 고를 수 있는 장르인지 → 같은 활동명이 있는지 → 만들 때의 규칙(장르 개수와 중복, domain).
    @Transactional
    public MusicArtistInfo create(CreateArtistCommand command) {
        if (!creators.isCreator(command.ownerCreatorId())) {
            throw new BusinessException(ContentErrorCode.CREATOR_REQUIRED);
        }
        List<MusicGenreCode> genreCodes = selectableGenres(command.genreCodes(), Set.of());
        if (artists.existsByOwnerAndName(command.ownerCreatorId(), command.name())) {
            throw new BusinessException(MusicErrorCode.ARTIST_NAME_DUPLICATED);
        }

        MusicArtist artist = MusicArtist.create(command.ownerCreatorId(), command.name(), command.bio(), genreCodes);
        return MusicArtistInfo.from(artists.save(artist));
    }

    // 아티스트를 고친다. 소유 창작자만 할 수 있고, 보내지 않은(null) 항목은 바꾸지 않는다.
    // 장르는 보내면 전체를 바꾼다. 빈 목록이면 모두 지운다.
    @Transactional
    public MusicArtistInfo update(UpdateArtistCommand command) {
        MusicArtist artist = artists.findById(command.artistId())
            .orElseThrow(() -> new BusinessException(MusicErrorCode.ARTIST_NOT_FOUND));
        if (!artist.getOwnerCreatorId().equals(command.requesterCreatorId())) {
            throw new BusinessException(MusicErrorCode.ARTIST_NOT_OWNED);
        }

        // 저장소를 읽는 확인을 먼저 끝낸다. 여기서 거절하면 아직 아무것도 바꾸지 않은 상태다.
        boolean renaming = command.name() != null && !command.name().equals(artist.getName());
        if (renaming && artists.existsByOwnerAndName(artist.getOwnerCreatorId(), command.name())) {
            throw new BusinessException(MusicErrorCode.ARTIST_NAME_DUPLICATED);
        }
        List<MusicGenreCode> newGenres = null;
        if (command.genreCodes() != null) {
            Set<String> attached = artist.getGenres().stream().map(MusicGenreCode::getValue).collect(Collectors.toSet());
            newGenres = selectableGenres(command.genreCodes(), attached);
        }

        // 바꾼다. 아티스트가 규칙 위반(장르 개수, 활동명)으로 거절하면 예외가 나가 저장하지 않고 트랜잭션이 되돌려진다.
        // 바꾼 뒤에는 저장소를 읽지 않는다. 읽으면 바뀐 값이 그 조회보다 먼저 DB로 나갈 수 있다(자동 flush).
        if (newGenres != null) {
            artist.changeGenres(newGenres);
        }
        if (renaming) {
            artist.rename(command.name());
        }
        if (command.bio() != null) {
            artist.updateProfile(command.bio());
        }
        return MusicArtistInfo.from(artists.save(artist));
    }

    // 새로 고르는 장르는 활성 코드여야 한다(BR-M22). 없는 코드나 꺼 둔 장르가 있으면 GENRE_NOT_SELECTABLE.
    // 이미 붙어 있는 장르(attached)는 그 뒤에 꺼졌더라도 그대로 둘 수 있다.
    // 활성 코드인지 먼저 보므로, 뒤에서 값 객체로 바꿀 때 형식 오류가 나지 않는다.
    private List<MusicGenreCode> selectableGenres(List<String> codes, Set<String> attached) {
        List<String> newlyChosen = codes.stream().filter(code -> !attached.contains(code)).distinct().toList();
        if (!newlyChosen.isEmpty()) {
            Set<String> selectable = genres.findActiveByCodes(newlyChosen).stream()
                .map(MusicGenre::getCode)
                .collect(Collectors.toSet());
            for (String code : newlyChosen) {
                if (!selectable.contains(code)) {
                    throw new BusinessException(MusicErrorCode.GENRE_NOT_SELECTABLE, "고를 수 없는 장르입니다: " + code);
                }
            }
        }
        return codes.stream().map(MusicGenreCode::new).toList();
    }
}
