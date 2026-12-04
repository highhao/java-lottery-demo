package com.robinstech.application.service.lottery;

import com.robinstech.application.base.service.BaseService;
import com.robinstech.application.controller.lottery.dto.CampaignSummaryDto;
import com.robinstech.application.dao.repository.CampaignRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class GetCampaignListService extends BaseService<Void, List<CampaignSummaryDto>> {
    private final CampaignRepository campaigns;

    @Override
    protected List<CampaignSummaryDto> processData(final Void input) {
        return campaigns.findByActiveTrueOrderByIdAsc().stream()
                .map(item -> new CampaignSummaryDto(item.getId(), item.getName())).toList();
    }
}
