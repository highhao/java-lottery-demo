package com.robinstech.application.service.lottery;

import com.robinstech.application.base.dto.ResponseDto;
import com.robinstech.application.base.service.BaseService;
import com.robinstech.application.controller.lottery.dto.DrawHistoryPageDto;
import com.robinstech.application.worker.lottery.LotteryQueryWorker;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class GetDrawHistoryService extends BaseService<GetDrawHistoryService.Input, DrawHistoryPageDto> {
    private final LotteryQueryWorker lotteryQueryWorker;

    public ResponseDto<DrawHistoryPageDto> request(final long campaignId, final String username, final int page) {
        return super.request(new Input(campaignId, username, page));
    }

    @Override
    protected DrawHistoryPageDto processData(final Input input) {
        return lotteryQueryWorker.history(input.campaignId(), input.username(), input.page());
    }

    record Input(long campaignId, String username, int page) { }
}
