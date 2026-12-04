package com.kvs.erp.exam.repo;

import com.kvs.erp.exam.entity.MarkChange;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface MarkChangeRepository extends JpaRepository<MarkChange, UUID>, JpaSpecificationExecutor<MarkChange> {
}
