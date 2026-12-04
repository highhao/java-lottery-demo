package com.robinstech.application.service.account;

import com.robinstech.application.base.service.BaseService;
import com.robinstech.application.controller.account.dto.IdentityDto;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

/** 依已驗證的使用者資訊產生身分回應。 */
@Service
public class GetIdentityService extends BaseService<Authentication, IdentityDto> {
    @Override
    protected IdentityDto processData(final Authentication authentication) {
        final boolean guest = authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_GUEST"));
        return new IdentityDto(guest ? "GUEST" : "MEMBER", guest ? "訪客" : authentication.getName());
    }
}
