package com.robinstech.application.dao.repository;

import com.robinstech.application.dao.entity.UserDrawCountDo;
import com.robinstech.application.dao.entity.id.UserDrawCountId;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserDrawCountRepository extends JpaRepository<UserDrawCountDo, UserDrawCountId> {
    Optional<UserDrawCountDo> findByCampaignIdAndUsername(Long campaignId, String username);

    /** 建立或增加累計次數，單筆 SQL 在資料庫內原子檢查活動上限。 */
    @Modifying
    @Query(value = """
            INSERT INTO user_draw_count(campaign_id, username, used_count)
            SELECT :campaignId, :username, :count WHERE :count <= :limit
            ON CONFLICT (campaign_id, username) DO UPDATE
            SET used_count = user_draw_count.used_count + EXCLUDED.used_count
            WHERE user_draw_count.used_count <= :limit - EXCLUDED.used_count
            """, nativeQuery = true)
    int consume(@Param("campaignId") long campaignId, @Param("username") String username,
                @Param("count") int count, @Param("limit") int limit);
}
