package com.robinstech.application.dao.repository;

import com.robinstech.application.dao.entity.DrawRequestDo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.UUID;
import java.util.List;

@Repository
public interface DrawRequestRepository extends JpaRepository<DrawRequestDo, UUID> {
    /** 使用唯一請求編號原子防重；重試時回傳影響筆數 0。 */
    @Modifying
    @Query(value = """
            INSERT INTO draw_request(id, campaign_id, username, draw_count)
            VALUES (:id, :campaignId, :username, :count)
            ON CONFLICT (id) DO NOTHING
            """, nativeQuery = true)
    int reserve(@Param("id") UUID id, @Param("campaignId") long campaignId,
                @Param("username") String username, @Param("count") int count);

    @Query(value = """
            SELECT * FROM draw_request
            WHERE campaign_id = :campaignId AND username = :username
            ORDER BY created_at DESC, id DESC LIMIT 11 OFFSET :offset
            """, nativeQuery = true)
    List<DrawRequestDo> history(@Param("campaignId") long campaignId, @Param("username") String username,
                                @Param("offset") long offset);

    boolean existsByIdAndCampaignIdAndUsername(UUID id, Long campaignId, String username);
}
