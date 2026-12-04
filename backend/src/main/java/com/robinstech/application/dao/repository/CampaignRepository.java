package com.robinstech.application.dao.repository;

import com.robinstech.application.dao.entity.CampaignDo;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CampaignRepository extends JpaRepository<CampaignDo, Long> {
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select c from CampaignDo c where c.id=:id")
    Optional<CampaignDo> findForDraw(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CampaignDo c where c.id=:id")
    Optional<CampaignDo> findForUpdate(@Param("id") Long id);

    boolean existsByIdAndOwnerUsername(Long id, String ownerUsername);

    @Modifying
    @Query("update CampaignDo c set c.noPrizeProbability=:noPrize, c.maxDrawsPerUser=:limit where c.id=:id")
    int configure(@Param("id") Long id, @Param("noPrize") int noPrize, @Param("limit") int limit);

    List<CampaignDo> findByActiveTrueOrderByIdAsc();
}
