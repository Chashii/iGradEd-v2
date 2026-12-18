package com.igraded.school;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface StudentRepository extends JpaRepository<Student, Long> {

    Optional<Student> findByUserId(Long userId);

    List<Student> findBySectionId(Long sectionId);

    List<Student> findBySectionIdAndStatus(Long sectionId, StudentStatus status);

    long countBySectionIdAndStatus(Long sectionId, StudentStatus status);

    long countBySectionIdAndStatusAndSex(Long sectionId, StudentStatus status, Sex sex);

    boolean existsByStudentNo(String studentNo);

    boolean existsByLrn(String lrn);

    boolean existsByLrnAndIdNot(String lrn, Long id);

    List<Student> findAllByIdIn(Collection<Long> ids);
}
