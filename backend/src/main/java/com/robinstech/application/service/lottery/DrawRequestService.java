package com.robinstech.application.service.lottery;

import com.robinstech.application.base.dto.ResponseDto;
import com.robinstech.application.base.service.BaseService;
import com.robinstech.application.controller.lottery.dio.DrawDio;
import com.robinstech.application.controller.lottery.dto.DrawDto;
import com.robinstech.application.worker.lottery.DrawWorker;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class DrawRequestService extends BaseService<DrawRequestService.Input, DrawDto> {
    private final DrawWorker drawWorker;

    public ResponseDto<DrawDto> request(final long campaignId, final String username, final DrawDio body) {
        return super.request(new Input(campaignId, username, body));
    }

    @Override
    protected DrawDto processData(final Input input) {
        return drawWorker.request(input.campaignId(), input.username(), input.body());
    }

    record Input(long campaignId, String username, DrawDio body) { }
}
