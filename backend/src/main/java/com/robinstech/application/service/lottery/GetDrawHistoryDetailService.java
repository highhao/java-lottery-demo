package com.robinstech.application.service.lottery;

import com.robinstech.application.base.dto.ResponseDto;
import com.robinstech.application.base.service.BaseService;
import com.robinstech.application.controller.lottery.dto.DrawHistoryDetailPageDto;
import com.robinstech.application.worker.lottery.LotteryQueryWorker;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

/** 查詢本使用者單次抽獎的明細。 */
@Service
@RequiredArgsConstructor
public class GetDrawHistoryDetailService extends BaseService<GetDrawHistoryDetailService.Input, DrawHistoryDetailPageDto> {
    private final LotteryQueryWorker lotteryQueryWorker;

    public ResponseDto<DrawHistoryDetailPageDto> request(final long campaignId, final String username,
                                                         final UUID requestId, final int page) {
        return super.request(new Input(campaignId, username, requestId, page));
    }

    @Override
    protected DrawHistoryDetailPageDto processData(final Input input) {
        return lotteryQueryWorker.historyDetails(input.campaignId(), input.username(), input.requestId(), input.page());
    }

    record Input(long campaignId, String username, UUID requestId, int page) { }
}
