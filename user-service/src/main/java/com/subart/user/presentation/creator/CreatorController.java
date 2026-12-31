package com.subart.user.presentation.creator;

import com.subart.user.application.creator.CreatorService;
import com.subart.user.presentation.creator.dto.CreatorResponse;
import com.subart.user.presentation.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;

@RestController
@RequiredArgsConstructor
public class CreatorController {
    private final CreatorService creators;

    @PostMapping("/creators")
    public CreatorResponse register(Principal principal) {
        return CreatorResponse.from(creators.register(CurrentUser.id(principal)));
    }

    @GetMapping("/internal/members/{memberId}/creator")
    public CreatorResponse findCreator(@PathVariable Long memberId) {
        return CreatorResponse.from(creators.findByUserId(memberId));
    }
}
