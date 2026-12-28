package com.subart.content.music.domain;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

// 아티스트 저장소. 구현은 infrastructure의 어댑터가 한다.
public interface MusicArtistRepository {

    Optional<MusicArtist> findById(UUID id);

    // 그 창작자에게 같은 활동명의 아티스트가 이미 있는지.
    boolean existsByOwnerAndName(UUID ownerCreatorId, String name);

    // 주어진 식별자의 아티스트가 모두 있는지.
    boolean existAll(Set<UUID> ids);

    // 새 아티스트를 저장하거나 바뀐 내용을 반영한다. 바로 DB에 반영한다.
    // 같은 창작자에게 같은 활동명이 이미 있으면 ARTIST_NAME_DUPLICATED를 던진다.
    // 먼저 확인하고 저장해도 그 사이에 같은 이름이 들어올 수 있어서 DB의 유일 조건이 마지막으로 막는다.
    MusicArtist save(MusicArtist artist);
}
