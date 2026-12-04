package com.robinstech.application.controller.account;

import com.robinstech.application.base.dto.ResponseDto;
import com.robinstech.application.controller.account.dto.GuestTokenDto;
import com.robinstech.application.controller.account.dto.IdentityDto;
import com.robinstech.application.service.account.CreateGuestService;
import com.robinstech.application.service.account.GetIdentityService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RequiredArgsConstructor
@Tag(name = "Identity", description = "訪客及會員身分")
@RequestMapping("/api/identity")
@RestController
public class IdentityController {
    private final CreateGuestService createGuestService;
    private final GetIdentityService getIdentityService;

    @PostMapping("/guest")
    @Operation(summary = "建立訪客身分")
    @PreAuthorize("permitAll()")
    public ResponseDto<GuestTokenDto> createGuest() {
        return createGuestService.request();
    }

    @GetMapping
    @Operation(summary = "查詢目前使用者身分")
    @PreAuthorize("hasAnyRole('GUEST', 'MEMBER')")
    public ResponseDto<IdentityDto> getIdentity(final Authentication authentication) {
        return getIdentityService.request(authentication);
    }
}
