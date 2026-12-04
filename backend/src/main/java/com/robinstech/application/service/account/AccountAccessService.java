package com.robinstech.application.service.account;

import com.robinstech.application.base.service.BaseService;
import com.robinstech.application.controller.account.dio.AccountAccessDio;
import com.robinstech.application.worker.account.AccountAccessWorker;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** 會員登入或首次建立帳號的 API 入口。 */
@RequiredArgsConstructor
@Service
public class AccountAccessService extends BaseService<AccountAccessDio, Void> {
    private final AccountAccessWorker accountAccessWorker;

    @Override
    protected Void processData(final AccountAccessDio input) {
        accountAccessWorker.access(input);
        return null;
    }
}
