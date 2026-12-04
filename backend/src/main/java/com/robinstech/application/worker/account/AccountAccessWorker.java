package com.robinstech.application.worker.account;

import com.robinstech.application.base.exception.BusinessException;
import com.robinstech.application.controller.account.dio.AccountAccessDio;
import com.robinstech.application.dao.entity.UserAccountDo;
import com.robinstech.application.dao.repository.UserAccountRepository;
import com.robinstech.application.enums.ErrorCodeEnum;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 同一交易內建立帳號或驗證既有密碼。
 */
@RequiredArgsConstructor
@Component
public class AccountAccessWorker {
    private final UserAccountRepository accounts;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public void access(final AccountAccessDio input) {
        UserAccountDo account = accounts.findById(input.username()).orElse(null);
        if (account == null) {
            // 示範活動保留給 player，避免新帳號接管該活動。
            if (input.username().equalsIgnoreCase("player")) {
                throw new BusinessException(ErrorCodeEnum.INVALID_CREDENTIALS);
            }
            if (accounts.insertIfAbsent(input.username(), passwordEncoder.encode(input.password())) == 1) {
                return;
            }
            // 另一請求先建立帳號時，仍需驗證其密碼。
            account = accounts.findById(input.username())
                    .orElseThrow(() -> new BusinessException(ErrorCodeEnum.INVALID_CREDENTIALS));
        }
        if (!passwordEncoder.matches(input.password(), account.getPasswordHash())) {
            throw new BusinessException(ErrorCodeEnum.INVALID_CREDENTIALS);
        }
    }
}
