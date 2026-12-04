package com.robinstech.application.worker.lottery;

import com.robinstech.application.base.exception.BusinessException;
import com.robinstech.application.dao.entity.CampaignDo;
import com.robinstech.application.dao.repository.CampaignRepository;
import com.robinstech.application.enums.ErrorCodeEnum;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** 活動狀態、設定和鎖定查詢。 */
@RequiredArgsConstructor
@Component
public class CampaignDataWorker {
    private final CampaignRepository campaigns;

    public boolean campaignActive(final long id) {
        return campaigns.findForDraw(id).map(CampaignDo::isActive).orElse(false);
    }

    public int campaignDrawLimit(final long id) {
        return campaign(id).getMaxDrawsPerUser();
    }

    public int noPrizeProbability(final long id) {
        return campaign(id).getNoPrizeProbability();
    }

    public boolean lockCampaignForConfiguration(final long id) {
        return campaigns.findForUpdate(id).isPresent();
    }

    public boolean isOwner(final long id, final String username) {
        return campaigns.existsByIdAndOwnerUsername(id, username);
    }

    public void updateCampaignConfiguration(final long id, final int noPrize, final int limit) {
        campaigns.configure(id, noPrize, limit);
    }

    public CampaignDo campaign(final long id) {
        return campaigns.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCodeEnum.CAMPAIGN_UNAVAILABLE));
    }
}
