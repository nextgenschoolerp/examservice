package com.kvs.erp.exam.repo;

import com.kvs.erp.exam.entity.CoScholasticGrade;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CoScholasticGradeRepository extends JpaRepository<CoScholasticGrade, UUID> {

    List<CoScholasticGrade> findByExamTermIdAndStudentIdIn(UUID examTermId, Collection<UUID> studentIds);

    Optional<CoScholasticGrade> findByExamTermIdAndStudentIdAndArea(UUID examTermId, UUID studentId, String area);
}
