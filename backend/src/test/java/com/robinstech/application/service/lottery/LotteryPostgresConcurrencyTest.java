package com.robinstech.application.service.lottery;

import com.robinstech.application.worker.lottery.DrawWorker;

import com.robinstech.application.controller.lottery.dio.DrawDio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("demo")
@EnabledIfEnvironmentVariable(named = "LOTTERY_TEST_DB_URL", matches = "^jdbc:postgresql://[^/?]+/lottery_test(?:\\?.*)?$")
class LotteryPostgresConcurrencyTest {
    @DynamicPropertySource
    static void database(final DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> System.getenv("LOTTERY_TEST_DB_URL"));
        registry.add("spring.datasource.username", () -> System.getenv().getOrDefault("LOTTERY_TEST_DB_USER", "lottery"));
        registry.add("spring.datasource.password", () -> System.getenv().getOrDefault("LOTTERY_TEST_DB_PASSWORD", "lottery"));
    }

    @Autowired private DrawWorker service;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private MockMvc mvc;
    @Autowired private com.robinstech.application.worker.account.GuestTokenWorker guests;
    @Autowired private org.springframework.transaction.PlatformTransactionManager transactionManager;

    @BeforeEach
    void reset() {
        jdbc.update("DELETE FROM draw_result");
        jdbc.update("DELETE FROM draw_request");
        jdbc.update("DELETE FROM prize WHERE campaign_id=1");
        jdbc.update("UPDATE campaign SET no_prize_probability=0, max_draws_per_user=20 WHERE id=1");
        jdbc.update("INSERT INTO prize(id,campaign_id,name,weight,stock) VALUES (1,1,'Gift',10000,1)");
        jdbc.update("DELETE FROM user_draw_count WHERE campaign_id=1");
    }

    @Test
    @DisplayName("不同使用者並行搶最後一份獎品時只有一人中獎")
    void lastPrizeCannotOversell() throws Exception {
        final List<String> results = parallel(List.of(
                () -> service.request(1, "player", new DrawDio(UUID.randomUUID(), 1)).results().get(0).prizeName(),
                () -> service.request(1, "admin", new DrawDio(UUID.randomUUID(), 1)).results().get(0).prizeName()));
        assertEquals(1, results.stream().filter("Gift"::equals).count());
        assertEquals(0, jdbc.queryForObject("SELECT stock FROM prize WHERE id=1", Integer.class));
    }

    @Test
    @DisplayName("32 位使用者同時競爭 5 份獎品，總中獎數不可超過庫存")
    void concurrentDrawsCannotExceedStock() throws Exception {
        jdbc.update("UPDATE prize SET stock=5 WHERE id=1");
        final List<Callable<String>> tasks = new ArrayList<>();
        for (int index = 0; index < 32; index++) {
            final String username = "concurrent_" + index;
            tasks.add(() -> service.request(1, username, new DrawDio(UUID.randomUUID(), 1)).results().get(0).prizeName());
        }
        final List<String> results = parallel(tasks);
        assertEquals(5, results.stream().filter("Gift"::equals).count());
        assertEquals(27, results.stream().filter("銘謝惠顧"::equals).count());
        assertEquals(0, jdbc.queryForObject("SELECT stock FROM prize WHERE id=1", Integer.class));
        assertEquals(32, jdbc.queryForObject("SELECT count(*) FROM draw_result", Integer.class));
    }

    @Test
    @DisplayName("兩位會員透過 API 同時參加共用活動，最後一份庫存只發出一次")
    void differentGuestsCompeteThroughApi() throws Exception {
        final String first = createMember();
        final String second = createMember();
        final UUID firstRequest = UUID.randomUUID();
        final UUID secondRequest = UUID.randomUUID();
        final List<Integer> statuses = parallel(List.of(
                () -> drawThroughApi(first, firstRequest),
                () -> drawThroughApi(second, secondRequest)));
        assertEquals(List.of(200, 200), statuses);
        assertEquals(1, jdbc.queryForObject("SELECT count(*) FROM draw_result WHERE request_id IN (?, ?) AND prize_id=1", Integer.class, firstRequest, secondRequest));
        assertEquals(0, jdbc.queryForObject("SELECT stock FROM prize WHERE id=1", Integer.class));
        assertEquals(2, jdbc.queryForObject("SELECT count(*) FROM draw_result WHERE request_id IN (?, ?)", Integer.class, firstRequest, secondRequest));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/campaigns/1/history")
                        .header("Authorization", first))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.data.items.length()").value(1))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.data.items[0].requestId").value(firstRequest.toString()))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.data.items[0].createdAt").exists())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.data.items[0].drawCount").value(1))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.data.items[0].summary[0].count").value(1));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/campaigns/1/history/" + firstRequest)
                        .header("Authorization", first))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.data.items[0].sequence").value(1));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/campaigns/1/history/" + firstRequest)
                        .header("Authorization", second))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isNotFound());
    }

    @Test
    @DisplayName("多次抽獎只列一筆摘要，展開後明細獨立分頁")
    void batchHistoryIsGroupedAndDetailsArePaged() throws Exception {
        final String guest = createMember();
        final UUID id = UUID.randomUUID();
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/campaigns/1/draws")
                        .header("Authorization", guest)
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("{\"requestId\":\"" + id + "\",\"count\":11}"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/campaigns/1/history")
                        .header("Authorization", guest))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.data.items.length()").value(1))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.data.items[0].drawCount").value(11))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.data.items[0].summary.length()").value(2));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/campaigns/1/history/" + id)
                        .header("Authorization", guest))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.data.items.length()").value(10))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.data.hasNext").value(true));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/campaigns/1/history/" + id + "?page=1")
                        .header("Authorization", guest))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.data.items.length()").value(1))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.data.hasNext").value(false));
    }

    @Test
    @DisplayName("不同會員查詢同一活動時共享庫存，抽獎次數各自計算")
    void guestsShareStockButHaveSeparateDrawCounts() throws Exception {
        final String first = createMember();
        final String second = createMember();
        assertEquals(200, drawThroughApi(first, UUID.randomUUID()));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/campaigns/1")
                        .header("Authorization", first))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.data.prizes[0].stock").value(0))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.data.remaining").value(19));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/campaigns/1")
                        .header("Authorization", second))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.data.prizes[0].stock").value(0))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.data.remaining").value(20));
    }

    private String createMember() {
        final String username = "member_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        final String password = "password123";
        jdbc.update("INSERT INTO user_account(username, password_hash) VALUES (?, ?)", username,
                new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().encode(password));
        return "Basic " + java.util.Base64.getEncoder().encodeToString(
                (username + ":" + password).getBytes(java.nio.charset.StandardCharsets.US_ASCII));
    }

    private int drawThroughApi(final String token, final UUID id) throws Exception {
        return mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/campaigns/1/draws")
                .header("Authorization", token)
                .contentType("application/json")
                .content("{\"requestId\":\"" + id + "\",\"count\":1}"))
                .andReturn().getResponse().getStatus();
    }

    @Test
    @DisplayName("同一帳號並行消耗最後一次資格時只允許一次成功")
    void sameUserCannotExceedEligibility() throws Exception {
        jdbc.update("UPDATE campaign SET max_draws_per_user=1 WHERE id=1");
        final List<Boolean> results = parallel(List.of(
                () -> tryDraw(UUID.randomUUID()), () -> tryDraw(UUID.randomUUID())));
        assertEquals(1, results.stream().filter(Boolean::booleanValue).count());
        assertEquals(1, jdbc.queryForObject("SELECT used_count FROM user_draw_count WHERE campaign_id=1 AND username='player'", Integer.class));
    }

    @Test
    @DisplayName("相同請求並行重試只扣除一次資格並返回相同結果")
    void duplicateRequestOnlyConsumesOnce() throws Exception {
        final UUID id = UUID.randomUUID();
        final List<List<com.robinstech.application.controller.lottery.dto.DrawDto.Result>> results = parallel(List.of(
                () -> service.request(1, "player", new DrawDio(id, 1)).results(),
                () -> service.request(1, "player", new DrawDio(id, 1)).results()));
        assertEquals(results.get(0), results.get(1));
        assertEquals(1, jdbc.queryForObject("SELECT used_count FROM user_draw_count WHERE campaign_id=1 AND username='player'", Integer.class));
        assertEquals(1, jdbc.queryForObject("SELECT count(*) FROM draw_result WHERE request_id=?", Integer.class, id));
    }

    @Test
    @DisplayName("扣除資格後發生業務錯誤時回滾資格與請求紀錄")
    void failureRollsBackEligibilityAndRequest() {
        jdbc.update("DELETE FROM prize WHERE campaign_id=1");
        final UUID id = UUID.randomUUID();
        assertThrows(com.robinstech.application.base.exception.BusinessException.class,
                () -> service.request(1, "player", new DrawDio(id, 1)));
        assertEquals(0, jdbc.queryForObject("SELECT count(*) FROM user_draw_count WHERE campaign_id=1 AND username='player'", Integer.class));
        assertEquals(0, jdbc.queryForObject("SELECT count(*) FROM draw_request WHERE id=?", Integer.class, id));
    }

    @Test
    @DisplayName("獎品扣庫存與結果寫入後若交易失敗，庫存、次數及結果一起回滾")
    void failureAfterAwardRollsBackWholeTransaction() {
        final UUID id = UUID.randomUUID();
        final var transaction = new org.springframework.transaction.support.TransactionTemplate(transactionManager);
        assertThrows(IllegalStateException.class, () -> transaction.execute(status -> {
            assertEquals("Gift", service.request(1, "player", new DrawDio(id, 1)).results().get(0).prizeName());
            assertEquals(0, jdbc.queryForObject("SELECT stock FROM prize WHERE id=1", Integer.class));
            throw new IllegalStateException("simulate failure before commit");
        }));
        assertEquals(1, jdbc.queryForObject("SELECT stock FROM prize WHERE id=1", Integer.class));
        assertEquals(0, jdbc.queryForObject("SELECT count(*) FROM user_draw_count WHERE campaign_id=1 AND username='player'", Integer.class));
        assertEquals(0, jdbc.queryForObject("SELECT count(*) FROM draw_request WHERE id=?", Integer.class, id));
        assertEquals(0, jdbc.queryForObject("SELECT count(*) FROM draw_result WHERE request_id=?", Integer.class, id));
    }

    @Test
    @DisplayName("剩餘次數足夠時可一次抽超過十次，超過剩餘次數整筆回滾")
    void batchCanExceedTenButNotRemaining() {
        jdbc.update("UPDATE prize SET stock=20 WHERE id=1");
        final UUID first = UUID.randomUUID();
        assertEquals(11, service.request(1, "player", new DrawDio(first, 11)).results().size());
        assertEquals(11, jdbc.queryForObject("SELECT used_count FROM user_draw_count WHERE campaign_id=1 AND username='player'", Integer.class));
        final UUID second = UUID.randomUUID();
        assertThrows(com.robinstech.application.base.exception.BusinessException.class,
                () -> service.request(1, "player", new DrawDio(second, 10)));
        assertEquals(11, jdbc.queryForObject("SELECT used_count FROM user_draw_count WHERE campaign_id=1 AND username='player'", Integer.class));
        assertEquals(0, jdbc.queryForObject("SELECT count(*) FROM draw_request WHERE id=?", Integer.class, second));
    }

    private boolean tryDraw(final UUID id) {
        try { service.request(1, "player", new DrawDio(id, 1)); return true; }
        catch (com.robinstech.application.base.exception.BusinessException exception) { return false; }
    }

    private static <T> List<T> parallel(final List<Callable<T>> tasks) throws Exception {
        final var executor = Executors.newFixedThreadPool(tasks.size());
        final var start = new CountDownLatch(1);
        try {
            final var futures = new ArrayList<java.util.concurrent.Future<T>>();
            for (final var task : tasks) futures.add(executor.submit(() -> { start.await(); return task.call(); }));
            start.countDown();
            final List<T> result = new ArrayList<>();
            for (final var future : futures) result.add(future.get(20, TimeUnit.SECONDS));
            return result;
        } finally { executor.shutdownNow(); }
    }
}
