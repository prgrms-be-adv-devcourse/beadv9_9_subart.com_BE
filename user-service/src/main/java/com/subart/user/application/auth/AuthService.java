package com.subart.user.application.auth;

import com.subart.common.error.BusinessException;
import com.subart.user.common.exception.EntityNotFoundException;
import com.subart.user.common.exception.ErrorCode;
import com.subart.user.domain.user.User;
import com.subart.user.domain.user.UserRepository;
import com.subart.user.domain.user.UserStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository users;
    private final AccessTokenIssuer tokens;

    // 회원 상태와 역할은 발급하는 순간의 값으로 토큰에 담긴다. 바뀌면 토큰이 만료될 때까지 늦게 반영된다.
    @Transactional(readOnly = true)
    public IssuedToken issueAccessToken(Long memberId) {
        User user = users.findById(memberId)
            .orElseThrow(() -> new EntityNotFoundException(ErrorCode.MEMBER_NOT_FOUND));
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.MEMBER_INACTIVE);
        }
        return tokens.issue(user.getId(), TokenRole.of(user));
    }
}
