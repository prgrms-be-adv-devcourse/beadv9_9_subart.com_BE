package com.subart.user.domain.creator;

import java.util.Optional;

public interface CreatorRepository {
    Creator save(Creator creator);

    Optional<Creator> findByUserId(Long userId);
}
