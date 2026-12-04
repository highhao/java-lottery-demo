package com.robinstech.application.dao.repository;

import com.robinstech.application.dao.entity.GuestAccessDo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface GuestAccessRepository extends JpaRepository<GuestAccessDo, String> {
}
