package com.robinstech.application.worker.lottery;

import com.robinstech.application.base.exception.BusinessException;
import com.robinstech.application.controller.lottery.dio.CreateCampaignDio;
import com.robinstech.application.controller.lottery.dto.CampaignSummaryDto;
import com.robinstech.application.dao.entity.CampaignDo;
import com.robinstech.application.dao.entity.PrizeDo;
import com.robinstech.application.dao.repository.CampaignRepository;
import com.robinstech.application.dao.repository.PrizeRepository;
import com.robinstech.application.enums.ErrorCodeEnum;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** 活動及預設獎品一起建立，避免只建立活動而缺少獎品。 */
@RequiredArgsConstructor
@Component
public class CreateCampaignWorker {
    private final CampaignRepository campaigns;
    private final PrizeRepository prizes;

    @Transactional
    public CampaignSummaryDto create(final String username, final CreateCampaignDio input) {
        final String name = input.name().trim();
        final CampaignDo campaign;
        try {
            campaign = campaigns.saveAndFlush(CampaignDo.builder()
                    .name(name).ownerUsername(username).active(true)
                    .noPrizeProbability(1000).maxDrawsPerUser(20).build());
        } catch (DataIntegrityViolationException exception) {
            if (exception.getCause() instanceof org.hibernate.exception.ConstraintViolationException constraint
                    && "uq_campaign_owner_name".equals(constraint.getConstraintName())) {
                throw new BusinessException(ErrorCodeEnum.CAMPAIGN_NAME_EXISTS);
            }
            throw exception;
        }
        final Long id = campaign.getId();
        prizes.saveAll(List.of(
                PrizeDo.builder().campaignId(id).name("優惠券").weight(4500).stock(100).build(),
                PrizeDo.builder().campaignId(id).name("禮物").weight(2700).stock(40).build(),
                PrizeDo.builder().campaignId(id).name("大獎").weight(1800).stock(10).build()));
        return new CampaignSummaryDto(id, name);
    }
}
