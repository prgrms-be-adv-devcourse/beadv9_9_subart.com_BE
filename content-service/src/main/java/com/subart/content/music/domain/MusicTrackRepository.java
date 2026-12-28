package com.subart.content.music.domain;

import java.util.Optional;
import java.util.UUID;

// 트랙 저장소. 구현은 infrastructure의 어댑터가 한다.
// 크레딧과 가격 버전의 저장소는 따로 두지 않는다. 트랙과 함께 읽고 저장한다.
public interface MusicTrackRepository {

    Optional<MusicTrack> findById(UUID id);

    // 그 ISRC를 쓰는 트랙이 플랫폼에 이미 있는지.
    boolean existsByIsrc(Isrc isrc);

    // 새 트랙을 저장하거나 바뀐 내용을 반영한다. 바로 DB에 반영한다.
    // 고칠 트랙은 같은 트랜잭션에서 findById로 읽은 것이어야 한다.
    // 읽은 뒤에 다른 요청이 같은 트랙을 바꿨으면 TRACK_EDIT_CONFLICT, 같은 ISRC가 먼저 들어왔으면 ISRC_DUPLICATED를 던진다.
    void save(MusicTrack track);
}
