package com.robinstech.application.controller.lottery;

import com.robinstech.application.configuration.SecurityConfiguration;
import com.robinstech.application.service.lottery.DrawRequestService;
import com.robinstech.application.service.lottery.ConfigureCampaignService;
import com.robinstech.application.service.lottery.GetCampaignService;
import com.robinstech.application.service.lottery.GetDrawHistoryService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.ActiveProfiles;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

@WebMvcTest(LotteryController.class)
@Import({SecurityConfiguration.class, com.robinstech.application.configuration.LocaleConfiguration.class})
@ActiveProfiles("demo")
class LotterySecurityTest {
    @Autowired private MockMvc mvc;
    @Autowired private org.springframework.context.MessageSource messageSource;
    @MockBean private com.robinstech.application.dao.repository.UserAccountRepository userAccountRepository;
    @MockBean private com.robinstech.application.worker.account.GuestTokenWorker guestService;
    @MockBean private DrawRequestService drawRequestService;
    @MockBean private ConfigureCampaignService configureCampaignService;
    @MockBean private GetCampaignService getCampaignService;
    @MockBean private GetDrawHistoryService getDrawHistoryService;
    @MockBean private com.robinstech.application.service.lottery.GetDrawHistoryDetailService getDrawHistoryDetailService;

    @Test
    @DisplayName("所有錯誤代碼都有繁中與英文訊息")
    void everyErrorHasTranslations() {
        final var codes = new java.util.HashSet<String>();
        for (final var error : com.robinstech.application.enums.ErrorCodeEnum.values()) {
            org.junit.jupiter.api.Assertions.assertTrue(codes.add(error.getCode()), "錯誤代碼不得重複");
            org.junit.jupiter.api.Assertions.assertFalse(messageSource.getMessage(error.getCode(), null, java.util.Locale.TAIWAN).isBlank());
            org.junit.jupiter.api.Assertions.assertFalse(messageSource.getMessage(error.getCode(), null, java.util.Locale.ENGLISH).isBlank());
            org.junit.jupiter.api.Assertions.assertNotEquals(messageSource.getMessage(error.getCode(), null, java.util.Locale.TAIWAN),
                    messageSource.getMessage(error.getCode(), null, java.util.Locale.ENGLISH));
        }
    }

    @Test
    @DisplayName("未登入時依語系回應，不改變認證錯誤碼")
    void authenticationErrorUsesLocale() throws Exception {
        mvc.perform(get("/api/campaigns/1").header("Accept-Language", "en-US"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("AUTH_003"))
                .andExpect(jsonPath("$.error").value("Please sign in or check your credentials"));
    }

    @Test
    @DisplayName("未登入不能查詢活動")
    void anonymousIsRejected() throws Exception {
        mvc.perform(get("/api/campaigns/1")).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "GUEST")
    @DisplayName("訪客可查詢活動，但抽獎被拒絕且不呼叫抽獎服務")
    void guestCanBrowseButCannotDraw() throws Exception {
        mvc.perform(get("/api/campaigns/1")).andExpect(status().isOk());
        mvc.perform(post("/api/campaigns/1/draws").contentType(MediaType.APPLICATION_JSON)
                .content("{\"requestId\":\"00000000-0000-0000-0000-000000000001\",\"count\":1}"))
                .andExpect(status().isForbidden());
        org.mockito.Mockito.verifyNoInteractions(drawRequestService);
    }

    @Test
    @WithMockUser(roles = "OTHER")
    @DisplayName("已登入但沒有玩家或管理員角色，不能查詢活動")
    void unrelatedRoleCannotViewCampaign() throws Exception {
        mvc.perform(get("/api/campaigns/1").header("Accept-Language", "en-US"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("AUTH_002"))
                .andExpect(jsonPath("$.error").value("Access denied"));
    }

    @Test
    @WithMockUser(username = "participant", roles = "MEMBER")
    @DisplayName("非建立者可查詢及參加共用活動，但不可修改設定")
    void participantMayDrawButCannotConfigure() throws Exception {
        org.mockito.Mockito.doThrow(new com.robinstech.application.base.exception.BusinessException(
                com.robinstech.application.enums.ErrorCodeEnum.FORBIDDEN_ACTIVITY))
                .when(configureCampaignService).request(org.mockito.ArgumentMatchers.eq(1L),
                        org.mockito.ArgumentMatchers.eq("participant"), org.mockito.ArgumentMatchers.any());
        mvc.perform(get("/api/campaigns/1")).andExpect(status().isOk());
        mvc.perform(post("/api/campaigns/1/draws").contentType(MediaType.APPLICATION_JSON)
                .content("{\"requestId\":\"00000000-0000-0000-0000-000000000001\",\"count\":1}"))
                .andExpect(status().isOk());
        mvc.perform(put("/api/campaigns/1/configuration").contentType(MediaType.APPLICATION_JSON).content("{\"maxDrawsPerUser\":20,\"prizes\":[{\"prizeId\":1,\"name\":\"Gift\",\"stock\":1,\"expectedStock\":1,\"probability\":90}]}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "MEMBER")
    @DisplayName("登入使用者可提交活動設定，擁有者由服務層驗證")
    void playerCanSubmitConfiguration() throws Exception {
        mvc.perform(put("/api/campaigns/1/configuration")
                .contentType(MediaType.APPLICATION_JSON).content("{\"maxDrawsPerUser\":20,\"prizes\":[{\"prizeId\":1,\"name\":\"Gift\",\"stock\":1,\"expectedStock\":1,\"probability\":90}]}"))
                .andExpect(status().isOk());
    }
    @Test
    @WithMockUser(roles = "MEMBER")
    @DisplayName("抽獎次數為零時回傳驗證錯誤，超過十次不因固定上限拒絕")
    void invalidDrawCountsAreRejected() throws Exception {
        final String id = "00000000-0000-0000-0000-000000000001";
        mvc.perform(post("/api/campaigns/1/draws").contentType(MediaType.APPLICATION_JSON)
                .content("{\"requestId\":\"" + id + "\",\"count\":0}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/campaigns/1/draws").contentType(MediaType.APPLICATION_JSON)
                .content("{\"requestId\":\"" + id + "\",\"count\":11}"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "MEMBER")
    @DisplayName("未提供請求編號時回傳驗證錯誤")
    void missingRequestIdIsRejected() throws Exception {
        mvc.perform(post("/api/campaigns/1/draws").contentType(MediaType.APPLICATION_JSON)
                .content("{\"count\":1}"))
                .andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @EnumSource(value = com.robinstech.application.enums.ErrorCodeEnum.class,
            names = {"CAMPAIGN_UNAVAILABLE", "DRAW_LIMIT_EXCEEDED", "NO_PRIZES"})
    @WithMockUser(roles = "MEMBER")
    @DisplayName("抽獎業務錯誤保留前端重試判斷使用的 code 與 HTTP 狀態")
    void drawErrorContractIsPreserved(final com.robinstech.application.enums.ErrorCodeEnum error) throws Exception {
        org.mockito.Mockito.doThrow(new com.robinstech.application.base.exception.BusinessException(error))
                .when(drawRequestService).request(org.mockito.ArgumentMatchers.eq(1L),
                        org.mockito.ArgumentMatchers.eq("user"), org.mockito.ArgumentMatchers.any());
        mvc.perform(post("/api/campaigns/1/draws").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"requestId\":\"00000000-0000-0000-0000-000000000001\",\"count\":1}"))
                .andExpect(status().is(error.getStatus().value()))
                .andExpect(jsonPath("$.code").value(error.getCode()))
                .andExpect(jsonPath("$.error").value(messageSource.getMessage(error.getCode(), null, java.util.Locale.TAIWAN)));
    }
    @Test
    @WithMockUser(roles = "MEMBER")
    @DisplayName("歷史分頁為負數時回傳用戶端錯誤")
    void negativeHistoryPageIsRejected() throws Exception {
        mvc.perform(get("/api/campaigns/1/history").param("page", "-1"))
                .andExpect(status().isBadRequest());
    }
}
