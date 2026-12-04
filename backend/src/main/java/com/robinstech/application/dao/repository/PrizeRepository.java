package com.robinstech.application.dao.repository;

import com.robinstech.application.dao.entity.PrizeDo;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PrizeRepository extends JpaRepository<PrizeDo, Long> {
    List<PrizeDo> findByCampaignIdOrderByIdAsc(Long campaignId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from PrizeDo p where p.campaignId = :campaignId order by p.id")
    List<PrizeDo> findForUpdate(@Param("campaignId") Long campaignId);

    /** 以資料庫條件更新防止庫存超抽；回傳影響筆數。 */
    @Modifying
    @Query("update PrizeDo p set p.stock = p.stock - 1 where p.id = :id and p.stock > 0")
    int consumeStock(@Param("id") Long id);

    @Modifying
    @Query("update PrizeDo p set p.name=:name, p.stock=:stock, p.weight=:weight where p.campaignId=:campaignId and p.id=:id")
    int configure(@Param("campaignId") long campaignId, @Param("id") long id,
                  @Param("name") String name, @Param("stock") int stock, @Param("weight") int weight);

}
