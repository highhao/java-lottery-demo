package com.robinstech.application.service.account;

import com.robinstech.application.base.exception.BusinessException;
import com.robinstech.application.controller.account.dio.AccountAccessDio;
import com.robinstech.application.dao.entity.UserAccountDo;
import com.robinstech.application.dao.repository.UserAccountRepository;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AccountAccessServiceTest {
    private final UserAccountRepository repository = mock(UserAccountRepository.class);
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final AccountAccessService service = new AccountAccessService(
            new com.robinstech.application.worker.account.AccountAccessWorker(repository, encoder));

    @Test
    @DisplayName("首次使用建立帳號，資料庫保存 BCrypt 雜湊而非明文")
    void firstAccessStoresPasswordHash() {
        when(repository.insertIfAbsent(eq("member1"), anyString())).thenReturn(1);
        service.request(new AccountAccessDio("member1", "password123"));
        final var hash = ArgumentCaptor.forClass(String.class);
        verify(repository).insertIfAbsent(eq("member1"), hash.capture());
        assertNotEquals("password123", hash.getValue());
        assertTrue(encoder.matches("password123", hash.getValue()));
    }

    @Test
    @DisplayName("既有帳號輸入正確密碼可登入，不修改密碼")
    void existingAccountVerifiesPassword() {
        final var account = mock(UserAccountDo.class);
        when(account.getPasswordHash()).thenReturn(encoder.encode("password123"));
        when(repository.findById("member1")).thenReturn(Optional.of(account));
        assertTrue(service.request(new AccountAccessDio("member1", "password123")).success());
        verify(repository, never()).insertIfAbsent(anyString(), anyString());
    }

    @Test
    @DisplayName("既有帳號密碼錯誤時拒絕登入")
    void wrongPasswordIsRejected() {
        final var account = mock(UserAccountDo.class);
        when(account.getPasswordHash()).thenReturn(encoder.encode("password123"));
        when(repository.findById("member1")).thenReturn(Optional.of(account));
        assertEquals("AUTH_001", assertThrows(BusinessException.class,
                () -> service.request(new AccountAccessDio("member1", "incorrect1"))).getCode());
    }

    @Test
    @DisplayName("同名帳號被其他請求先建立時，仍須驗證密碼")
    void concurrentCreationDoesNotBypassPasswordVerification() {
        final var account = mock(UserAccountDo.class);
        when(account.getPasswordHash()).thenReturn(encoder.encode("password123"));
        when(repository.findById("member1")).thenReturn(Optional.empty(), Optional.of(account));
        when(repository.insertIfAbsent(eq("member1"), anyString())).thenReturn(0);
        assertEquals("AUTH_001", assertThrows(BusinessException.class,
                () -> service.request(new AccountAccessDio("member1", "incorrect1"))).getCode());
    }
}
