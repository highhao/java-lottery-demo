package com.robinstech.application.service.lottery;

import com.robinstech.application.base.dto.ResponseDto;
import com.robinstech.application.base.service.BaseService;
import com.robinstech.application.controller.lottery.dto.CampaignDto;
import com.robinstech.application.worker.lottery.LotteryQueryWorker;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class GetCampaignService extends BaseService<GetCampaignService.Input, CampaignDto> {
    private final LotteryQueryWorker lotteryQueryWorker;

    public ResponseDto<CampaignDto> request(final long campaignId, final String username) {
        return super.request(new Input(campaignId, username));
    }

    @Override
    protected CampaignDto processData(final Input input) {
        return lotteryQueryWorker.campaign(input.campaignId(), input.username());
    }

    record Input(long campaignId, String username) { }
}
