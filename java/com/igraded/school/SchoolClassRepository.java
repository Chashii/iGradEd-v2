package com.igraded.school;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SchoolClassRepository extends JpaRepository<SchoolClass, Long> {

    List<SchoolClass> findByTeacherIdOrderByNameAscSubjectAsc(Long teacherId);

    List<SchoolClass> findBySectionIdInOrderByNameAscSubjectAsc(Collection<Long> sectionIds);

    List<SchoolClass> findBySectionIdOrderBySubjectAsc(Long sectionId);

    boolean existsByTeacherIdAndSectionIdAndSubjectIgnoreCase(Long teacherId, Long sectionId, String subject);

    boolean existsBySectionIdAndTeacherId(Long sectionId, Long teacherId);
}
