package com.robinstech.application.controller.account;

import com.robinstech.application.configuration.SecurityConfiguration;
import com.robinstech.application.dao.repository.UserAccountRepository;
import com.robinstech.application.worker.account.GuestTokenWorker;
import com.robinstech.application.service.account.AccountAccessService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AccountController.class)
@Import({SecurityConfiguration.class, com.robinstech.application.configuration.LocaleConfiguration.class})
@ActiveProfiles("demo")
class AccountControllerTest {
    @Autowired private MockMvc mvc;
    @MockBean private AccountAccessService accountAccessService;
    @MockBean private UserAccountRepository accounts;
    @MockBean private GuestTokenWorker guests;

    @Test
    @DisplayName("英文語系的輸入驗證保留固定錯誤碼")
    void validationUsesEnglishLocale() throws Exception {
        mvc.perform(post("/api/accounts/access").header("Accept-Language", "en-US")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"ab\",\"password\":\"secret\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("SYS_002"))
                .andExpect(jsonPath("$.error").value(org.hamcrest.Matchers.containsString("Username must contain")));
    }

    @Test
    @DisplayName("帳號過短及密碼過短時回傳清楚提示，不包含輸入密碼")
    void invalidRegistrationReturnsSafeFieldMessages() throws Exception {
        mvc.perform(post("/api/accounts/access").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"ab\",\"password\":\"secret\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("SYS_002"))
                .andExpect(jsonPath("$.error").value(org.hamcrest.Matchers.containsString("帳號須為 3 至 32")))
                .andExpect(jsonPath("$.error").value(org.hamcrest.Matchers.containsString("密碼須為 8 至 64")))
                .andExpect(jsonPath("$.error").value(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("secret"))));
    }

    @Test
    @DisplayName("帳號包含中文字時顯示帳號規則")
    void nonAsciiUsernameShowsRule() throws Exception {
        mvc.perform(post("/api/accounts/access").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"中文帳號\",\"password\":\"password123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(org.hamcrest.Matchers.containsString("帳號須為 3 至 32")));
    }
}
