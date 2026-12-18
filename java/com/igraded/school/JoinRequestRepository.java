package com.igraded.school;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface JoinRequestRepository extends JpaRepository<JoinRequest, Long> {

    List<JoinRequest> findBySectionIdAndStatusOrderByCreatedAtAsc(Long sectionId, JoinStatus status);

    long countBySectionIdAndStatus(Long sectionId, JoinStatus status);

    Optional<JoinRequest> findBySectionIdAndStudentId(Long sectionId, Long studentId);

    List<JoinRequest> findByStudentId(Long studentId);

    void deleteByStudentId(Long studentId);
}
