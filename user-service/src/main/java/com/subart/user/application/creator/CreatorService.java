package com.subart.user.application.creator;

import com.subart.user.application.creator.dto.CreatorInfo;
import com.subart.user.common.exception.EntityNotFoundException;
import com.subart.user.common.exception.ErrorCode;
import com.subart.user.domain.creator.Creator;
import com.subart.user.domain.creator.CreatorRepository;
import com.subart.user.domain.user.Role;
import com.subart.user.domain.user.User;
import com.subart.user.domain.user.UserStatus;
import com.subart.user.domain.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CreatorService {
    private final UserRepository users;
    private final CreatorRepository creators;

    @Transactional
    public CreatorInfo register(Long userId) {
        // 같은 회원의 동시 등록을 직렬화해 재요청에도 같은 창작자 ID를 돌려준다.
        User user = lockUser(userId);
        user.becomeCreator();
        Creator creator = creators.findByUserId(userId)
            .orElseGet(() -> creators.save(Creator.register(userId)));
        return toInfo(creator, user);
    }

    // 회원 계정과 기존 주문·정산에서 참조하는 창작자 ID를 남긴다.
    @Transactional
    public void endQualification(Long userId) {
        User user = lockUser(userId);
        user.revokeCreatorRole();
    }

    private User lockUser(Long userId) {
        return users.findByIdForUpdate(userId)
            .orElseThrow(() -> new EntityNotFoundException(ErrorCode.MEMBER_NOT_FOUND));
    }

    private CreatorInfo toInfo(Creator creator, User user) {
        boolean active = creator.canPublishAndSell(user.getId(),
            user.getStatus() == UserStatus.ACTIVE, user.hasRole(Role.CREATOR));
        return new CreatorInfo(creator.getId(), active);
    }

    @Transactional(readOnly = true)
    public CreatorInfo findByUserId(Long userId) {
        User user = users.findById(userId)
            .orElseThrow(() -> new EntityNotFoundException(ErrorCode.MEMBER_NOT_FOUND));
        return creators.findByUserId(userId)
            .map(creator -> toInfo(creator, user))
            .orElseThrow(CreatorNotFoundException::new);
    }
}
