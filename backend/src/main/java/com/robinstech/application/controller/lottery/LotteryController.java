package com.robinstech.application.controller.lottery;

import com.robinstech.application.base.dto.ResponseDto;
import com.robinstech.application.controller.lottery.dio.DrawDio;
import com.robinstech.application.controller.lottery.dio.ProbabilityConfigDio;
import com.robinstech.application.controller.lottery.dto.CampaignDto;
import com.robinstech.application.controller.lottery.dto.DrawDto;
import com.robinstech.application.controller.lottery.dto.DrawHistoryPageDto;
import com.robinstech.application.controller.lottery.dto.DrawHistoryDetailPageDto;
import com.robinstech.application.service.lottery.ConfigureCampaignService;
import com.robinstech.application.service.lottery.DrawRequestService;
import com.robinstech.application.service.lottery.GetCampaignService;
import com.robinstech.application.service.lottery.GetDrawHistoryService;
import com.robinstech.application.service.lottery.GetDrawHistoryDetailService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/campaigns/{campaignId}")
@RequiredArgsConstructor
@Validated
@Tag(name = "Lottery", description = "活動查詢及抽獎操作")
@SecurityRequirements({@SecurityRequirement(name = "basicAuth"), @SecurityRequirement(name = "guestBearer")})
public class LotteryController {
    private final DrawRequestService drawRequestService;
    private final GetCampaignService getCampaignService;
    private final GetDrawHistoryService getDrawHistoryService;
    private final GetDrawHistoryDetailService getDrawHistoryDetailService;
    private final ConfigureCampaignService configureCampaignService;

    @PutMapping("/configuration")
    @Operation(summary = "活動建立者設定獎品、機率及次數上限")
    @PreAuthorize("hasRole('MEMBER')")
    public ResponseDto<Void> configure(@PathVariable final long campaignId,
                                       @Valid @RequestBody final ProbabilityConfigDio input,
                                       final Authentication authentication) {
        return configureCampaignService.request(campaignId, authentication.getName(), input);
    }

    @GetMapping
    @Operation(summary = "查詢活動獎品及剩餘抽獎次數")
    @PreAuthorize("hasAnyRole('GUEST', 'MEMBER')")
    public ResponseDto<CampaignDto> getCampaign(@PathVariable final long campaignId, final Authentication authentication) {
        return getCampaignService.request(campaignId, authentication.getName());
    }

    @GetMapping("/history")
    @Operation(summary = "查詢目前使用者的抽獎紀錄")
    @PreAuthorize("hasAnyRole('GUEST', 'MEMBER')")
    public ResponseDto<DrawHistoryPageDto> getMyHistory(
            @PathVariable final long campaignId,
            @RequestParam(defaultValue = "0") @Min(0) @Max(1000000) final int page,
            final Authentication authentication) {
        return getDrawHistoryService.request(campaignId, authentication.getName(), page);
    }

    @GetMapping("/history/{requestId}")
    @Operation(summary = "查詢本人單次抽獎的明細")
    @PreAuthorize("hasAnyRole('GUEST', 'MEMBER')")
    public ResponseDto<DrawHistoryDetailPageDto> getMyHistoryDetails(
            @PathVariable final long campaignId, @PathVariable final UUID requestId,
            @RequestParam(defaultValue = "0") @Min(0) @Max(1000000) final int page,
            final Authentication authentication) {
        return getDrawHistoryDetailService.request(campaignId, authentication.getName(), requestId, page);
    }

    @PostMapping("/draws")
    @Operation(summary = "執行單次或批次抽獎")
    @PreAuthorize("hasAnyRole('GUEST', 'MEMBER')")
    public ResponseDto<DrawDto> draw(@PathVariable final long campaignId, @Valid @RequestBody final DrawDio input, final Authentication authentication) {
        return drawRequestService.request(campaignId, authentication.getName(), input);
    }
}
