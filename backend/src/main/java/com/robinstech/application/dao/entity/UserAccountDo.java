package com.robinstech.application.dao.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 註冊帳號僅保存密碼雜湊與會員等級。 */
@Entity
@Table(name = "user_account")
@Getter
@NoArgsConstructor
public class UserAccountDo {
    @Id
    @Column(length = 80)
    private String username;
    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

}
