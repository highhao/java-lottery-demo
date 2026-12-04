package com.robinstech.application.service.lottery;

import com.robinstech.application.base.dto.ResponseDto;
import com.robinstech.application.base.service.BaseService;
import com.robinstech.application.controller.lottery.dio.ProbabilityConfigDio;
import com.robinstech.application.worker.lottery.ConfigureCampaignWorker;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ConfigureCampaignService extends BaseService<ConfigureCampaignService.Input, Void> {
    private final ConfigureCampaignWorker configureCampaignWorker;

    public ResponseDto<Void> request(final long campaignId, final String username, final ProbabilityConfigDio body) {
        return super.request(new Input(campaignId, username, body));
    }

    @Override
    protected Void processData(final Input input) {
        configureCampaignWorker.configure(input.campaignId(), input.body(), input.username());
        return null;
    }

    record Input(long campaignId, String username, ProbabilityConfigDio body) { }
}
