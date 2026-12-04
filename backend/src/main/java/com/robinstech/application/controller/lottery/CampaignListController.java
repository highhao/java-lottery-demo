package com.robinstech.application.controller.lottery;

import com.robinstech.application.base.dto.ResponseDto;
import com.robinstech.application.controller.lottery.dio.CreateCampaignDio;
import com.robinstech.application.controller.lottery.dto.CampaignSummaryDto;
import com.robinstech.application.service.lottery.CreateCampaignService;
import com.robinstech.application.service.lottery.GetCampaignListService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/campaigns")
@RequiredArgsConstructor
@SecurityRequirements({@SecurityRequirement(name = "basicAuth"), @SecurityRequirement(name = "guestBearer")})
public class CampaignListController {
    private final GetCampaignListService getCampaignListService;
    private final CreateCampaignService createCampaignService;

    @GetMapping
    @Operation(summary = "查詢可參加的活動")
    @PreAuthorize("hasAnyRole('GUEST', 'MEMBER')")
    public ResponseDto<List<CampaignSummaryDto>> list() {
        return getCampaignListService.request();
    }

    @PostMapping
    @Operation(summary = "會員建立活動")
    @PreAuthorize("hasRole('MEMBER')")
    public ResponseDto<CampaignSummaryDto> create(@Valid @RequestBody final CreateCampaignDio input,
                                                   final Authentication authentication) {
        return createCampaignService.request(authentication.getName(), input);
    }
}
