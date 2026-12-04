package com.robinstech.application.dao.repository;

import com.robinstech.application.dao.entity.DrawResultDo;
import com.robinstech.application.dao.entity.id.DrawResultId;
import com.robinstech.application.dao.projection.DrawSummaryProjection;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface DrawResultRepository extends JpaRepository<DrawResultDo, DrawResultId> {
    @Modifying
    @Query(value = """
            INSERT INTO draw_result(request_id, sequence, prize_id, prize_name)
            VALUES (:id, :seq, :prizeId, :name)
            """, nativeQuery = true)
    int insertResult(@Param("id") UUID id, @Param("seq") int sequence, @Param("prizeId") Long prizeId, @Param("name") String name);
    List<DrawResultDo> findByRequestIdOrderBySequenceAsc(UUID requestId);
    /** 僅統計本頁請求，避免將所有抽獎明細載入應用程式。 */
    @Query(value = """
            SELECT request_id AS "requestId", prize_id AS "prizeId", prize_name AS "prizeName", count(*) AS "total"
            FROM draw_result WHERE request_id IN (:ids)
            GROUP BY request_id, prize_id, prize_name
            ORDER BY prize_name
            """, nativeQuery = true)
    List<DrawSummaryProjection> summaries(@Param("ids") List<UUID> ids);

    @Query(value = """
            SELECT * FROM draw_result WHERE request_id = :requestId
            ORDER BY sequence LIMIT 11 OFFSET :offset
            """, nativeQuery = true)
    List<DrawResultDo> details(@Param("requestId") UUID requestId, @Param("offset") long offset);
}
