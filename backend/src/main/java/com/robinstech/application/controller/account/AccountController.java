package com.robinstech.application.controller.account;

import com.robinstech.application.base.dto.ResponseDto;
import com.robinstech.application.controller.account.dio.AccountAccessDio;
import com.robinstech.application.service.account.AccountAccessService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RequiredArgsConstructor
@Tag(name = "Account", description = "會員登入與首次註冊")
@RequestMapping("/api/accounts")
@RestController
public class AccountController {
    private final AccountAccessService accountAccessService;

    @PostMapping("/access")
    @Operation(summary = "登入會員；帳號不存在時建立會員")
    @PreAuthorize("permitAll()")
    public ResponseDto<Void> access(@Valid @RequestBody final AccountAccessDio input) {
        return accountAccessService.request(input);
    }
}
