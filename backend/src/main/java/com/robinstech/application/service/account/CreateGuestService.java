package com.robinstech.application.service.account;

import com.robinstech.application.base.service.BaseService;
import com.robinstech.application.controller.account.dto.GuestTokenDto;
import com.robinstech.application.worker.account.GuestTokenWorker;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** 建立訪客識別並回傳憑證。 */
@RequiredArgsConstructor
@Service
public class CreateGuestService extends BaseService<Void, GuestTokenDto> {
    private final GuestTokenWorker guestTokenWorker;

    @Override
    protected GuestTokenDto processData(final Void input) {
        return new GuestTokenDto(guestTokenWorker.create());
    }
}
