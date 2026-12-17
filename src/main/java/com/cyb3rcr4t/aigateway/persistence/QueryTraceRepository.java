package com.cyb3rcr4t.aigateway.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QueryTraceRepository extends JpaRepository<QueryTraceEntity, String> {

    List<QueryTraceEntity> findTop20ByOrderByCreatedAtDesc();
}
