package com.subart.user.application.user;

import com.subart.user.application.user.dto.RegisterUserCommand;
import com.subart.user.application.user.dto.UserInfo;
import com.subart.user.application.user.dto.UserProfileInfo;
import com.subart.user.common.exception.EntityNotFoundException;
import com.subart.user.common.exception.ErrorCode;
import com.subart.user.domain.user.User;
import com.subart.user.domain.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepository;

    public UserInfo register(RegisterUserCommand command) {
        User user = User.register(command.email(), command.name(), command.phoneNumber(), command.nickname());
        return UserInfo.from(userRepository.save(user));
    }

    public UserInfo getUser(Long userId) {
        return UserInfo.from(findUser(userId));
    }

    public UserProfileInfo getMyProfile(Long userId) {
        return UserProfileInfo.from(findUser(userId));
    }

    private User findUser(Long userId) {
        return userRepository.findById(userId)
            .orElseThrow(() -> new EntityNotFoundException(ErrorCode.MEMBER_NOT_FOUND));
    }
}
