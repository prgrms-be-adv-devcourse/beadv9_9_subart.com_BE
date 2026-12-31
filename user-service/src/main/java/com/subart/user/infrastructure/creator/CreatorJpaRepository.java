package com.subart.user.infrastructure.creator;

import com.subart.user.domain.creator.Creator;
import com.subart.user.domain.creator.CreatorRepository;
import org.springframework.data.repository.Repository;

public interface CreatorJpaRepository extends Repository<Creator, Long>, CreatorRepository {
}
