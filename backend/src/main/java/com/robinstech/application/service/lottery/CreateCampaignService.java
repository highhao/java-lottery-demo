package com.robinstech.application.service.lottery;

import com.robinstech.application.base.dto.ResponseDto;
import com.robinstech.application.base.service.BaseService;
import com.robinstech.application.controller.lottery.dio.CreateCampaignDio;
import com.robinstech.application.controller.lottery.dto.CampaignSummaryDto;
import com.robinstech.application.worker.lottery.CreateCampaignWorker;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** 建立共用抽獎活動的 API 入口。 */
@RequiredArgsConstructor
@Service
public class CreateCampaignService extends BaseService<CreateCampaignService.Input, CampaignSummaryDto> {
    private final CreateCampaignWorker createCampaignWorker;

    public ResponseDto<CampaignSummaryDto> request(final String username, final CreateCampaignDio input) {
        return super.request(new Input(username, input));
    }

    @Override
    protected CampaignSummaryDto processData(final Input input) {
        return createCampaignWorker.create(input.username(), input.body());
    }

    record Input(String username, CreateCampaignDio body) { }
}
