package com.subart.user.presentation.creator.dto;

import com.subart.user.application.creator.dto.CreatorInfo;

public record CreatorResponse(Long creatorId, boolean active) {
    public static CreatorResponse from(CreatorInfo info) {
        return new CreatorResponse(info.creatorId(), info.active());
    }
}
