package com.robinstech.application.service.account;

import com.robinstech.application.worker.account.GuestTokenWorker;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("demo")
@EnabledIfEnvironmentVariable(named = "LOTTERY_TEST_DB_URL", matches = "^jdbc:postgresql://[^/?]+/lottery_test(?:\\?.*)?$")
class IdentityDatabaseTest {
    @DynamicPropertySource
    static void database(final DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> System.getenv("LOTTERY_TEST_DB_URL"));
        registry.add("spring.datasource.username", () -> System.getenv().getOrDefault("LOTTERY_TEST_DB_USER", "lottery"));
        registry.add("spring.datasource.password", () -> System.getenv().getOrDefault("LOTTERY_TEST_DB_PASSWORD", "lottery"));
    }

    @Autowired GuestTokenWorker guests;
    @Autowired AccountAccessService accessService;
    @Autowired com.robinstech.application.dao.repository.UserAccountRepository accounts;
    @Autowired org.springframework.security.crypto.password.PasswordEncoder encoder;
    @Autowired MockMvc mvc;
    @Autowired com.robinstech.application.worker.lottery.CreateCampaignWorker createCampaignWorker;
    @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;

    @Test
    @DisplayName("訪客可瀏覽但不能抽獎或設定；會員可建立活動")
    void guestIsolationAndMemberRegistration() throws Exception {
        final String first = guests.create();
        final String second = guests.create();
        final String firstName = guests.authenticate(first);
        final String secondName = guests.authenticate(second);
        assertNotEquals(firstName, secondName);
        mvc.perform(get("/api/identity").header("Authorization", "Bearer " + first))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.identity").value("GUEST"));
        mvc.perform(get("/api/campaigns/1").header("Authorization", "Bearer " + second)).andExpect(status().isOk());
        mvc.perform(get("/api/campaigns/1").header("Authorization", "Bearer " + first)).andExpect(status().isOk());
        final UUID requestId = UUID.randomUUID();
        final Integer stockBefore = jdbc.queryForObject("SELECT stock FROM prize WHERE campaign_id=1 ORDER BY id LIMIT 1", Integer.class);
        mvc.perform(post("/api/campaigns/1/draws").header("Authorization", "Bearer " + first)
                .contentType("application/json").content("{\"requestId\":\"" + requestId + "\",\"count\":1}"))
                .andExpect(status().isForbidden());
        assertEquals(stockBefore, jdbc.queryForObject("SELECT stock FROM prize WHERE campaign_id=1 ORDER BY id LIMIT 1", Integer.class));
        assertEquals(0, jdbc.queryForObject("SELECT count(*) FROM draw_request WHERE id=?", Integer.class, requestId));
        mvc.perform(put("/api/campaigns/1/configuration").header("Authorization", "Bearer " + first)
                .contentType("application/json").content("{\"maxDrawsPerUser\":20,\"prizes\":[{\"prizeId\":1,\"name\":\"Gift\",\"stock\":1,\"expectedStock\":1,\"probability\":90}]}"))
                .andExpect(status().isForbidden());
        final String username = "test_" + UUID.randomUUID().toString().replace("-", "").substring(0, 20);
        mvc.perform(post("/api/accounts/access").contentType("application/json").content("{\"username\":\"" + username + "\",\"password\":\"password123\"}"))
                .andExpect(status().isOk());
        final String member = "Basic " + Base64.getEncoder().encodeToString((username + ":password123").getBytes(StandardCharsets.US_ASCII));
        mvc.perform(get("/api/identity").header("Authorization", member)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.identity").value("MEMBER"))
                .andExpect(jsonPath("$.data.displayName").value(username));
        mvc.perform(post("/api/campaigns").header("Authorization", member).contentType("application/json")
                .content("{\"name\":\"測試活動\"}")).andExpect(status().isOk());
        mvc.perform(post("/api/campaigns").header("Authorization", member).contentType("application/json")
                .content("{\"name\":\"測試活動\"}")).andExpect(status().isConflict());
        mvc.perform(post("/api/campaigns").header("Authorization", "Bearer " + first).contentType("application/json")
                .content("{\"name\":\"訪客活動\"}")).andExpect(status().isForbidden());
        mvc.perform(get("/api/campaigns").header("Authorization", member))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data[0].id").value(1));
    }

    @Test
    @DisplayName("活動名稱包含 SQL 注入字元時只當作文字儲存，不影響資料表")
    void sqlInjectionCharactersRemainLiteral() throws Exception {
        final String username = "sql_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        final String name = "Sale'); DROP TABLE prize; --";
        final var created = createCampaignWorker.create(username,
                new com.robinstech.application.controller.lottery.dio.CreateCampaignDio(name));

        assertEquals(name, jdbc.queryForObject("SELECT name FROM campaign WHERE id = ?", String.class, created.id()));
        assertEquals(3, jdbc.queryForObject("SELECT count(*) FROM prize WHERE campaign_id = ?", Integer.class, created.id()));
        assertNotNull(jdbc.queryForObject("SELECT to_regclass('public.prize')", String.class));
    }
    @Test
    @DisplayName("不同密碼並行首次使用相同帳號時，只能有一個成功且資料庫僅有一個雜湊")
    void concurrentFirstAccessOnlyAcceptsWinningPassword() throws Exception {
        final String username = "race_" + UUID.randomUUID().toString().replace("-", "").substring(0, 20);
        final var start = new java.util.concurrent.CountDownLatch(1);
        final var executor = java.util.concurrent.Executors.newFixedThreadPool(2);
        try {
            final var first = executor.submit(() -> tryAccess(start, username, "passwordA1"));
            final var second = executor.submit(() -> tryAccess(start, username, "passwordB1"));
            start.countDown();
            final boolean firstSuccess = first.get(20, java.util.concurrent.TimeUnit.SECONDS);
            final boolean secondSuccess = second.get(20, java.util.concurrent.TimeUnit.SECONDS);
            assertNotEquals(firstSuccess, secondSuccess);
            final String hash = accounts.findById(username).orElseThrow().getPasswordHash();
            assertTrue(encoder.matches(firstSuccess ? "passwordA1" : "passwordB1", hash));
            assertFalse(encoder.matches(firstSuccess ? "passwordB1" : "passwordA1", hash));
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    @DisplayName("同一會員並行建立同名活動時，只有一筆活動與一組獎品")
    void concurrentCampaignCreationKeepsOneActivity() throws Exception {
        final String username = "owner_" + UUID.randomUUID().toString().replace("-", "").substring(0, 20);
        final var start = new java.util.concurrent.CountDownLatch(1);
        final var executor = java.util.concurrent.Executors.newFixedThreadPool(2);
        try {
            final var first = executor.submit(() -> tryCreateCampaign(start, username));
            final var second = executor.submit(() -> tryCreateCampaign(start, username));
            start.countDown();
            assertNotEquals(first.get(20, java.util.concurrent.TimeUnit.SECONDS),
                    second.get(20, java.util.concurrent.TimeUnit.SECONDS));
            assertEquals(1, jdbc.queryForObject("SELECT count(*) FROM campaign WHERE owner_username=? AND name=?",
                    Integer.class, username, "活動"));
            assertEquals(3, jdbc.queryForObject("SELECT count(*) FROM prize WHERE campaign_id IN (SELECT id FROM campaign WHERE owner_username=?)",
                    Integer.class, username));
        } finally {
            executor.shutdownNow();
        }
    }

    private boolean tryCreateCampaign(final java.util.concurrent.CountDownLatch start, final String username) throws Exception {
        start.await();
        try {
            createCampaignWorker.create(username, new com.robinstech.application.controller.lottery.dio.CreateCampaignDio("活動"));
            return true;
        } catch (com.robinstech.application.base.exception.BusinessException exception) {
            assertEquals("LOT_005", exception.getCode());
            return false;
        }
    }

    private boolean tryAccess(final java.util.concurrent.CountDownLatch start, final String username, final String password) throws Exception {
        start.await();
        try {
            accessService.request(new com.robinstech.application.controller.account.dio.AccountAccessDio(username, password));
            return true;
        } catch (com.robinstech.application.base.exception.BusinessException exception) {
            assertEquals("AUTH_001", exception.getCode());
            return false;
        }
    }
}
