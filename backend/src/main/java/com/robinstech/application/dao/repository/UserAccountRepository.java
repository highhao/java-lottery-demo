package com.robinstech.application.dao.repository;

import com.robinstech.application.dao.entity.UserAccountDo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface UserAccountRepository extends JpaRepository<UserAccountDo, String> {
    /** 由資料庫主鍵保證並行首次登入不會建立重複帳號。 */
    @Modifying
    @Query(value = """
            INSERT INTO user_account(username, password_hash)
            VALUES (:username, :hash)
            ON CONFLICT (username) DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(@Param("username") String username, @Param("hash") String passwordHash);
}
