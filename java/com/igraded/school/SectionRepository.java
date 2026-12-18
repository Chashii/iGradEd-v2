package com.igraded.school;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SectionRepository extends JpaRepository<Section, Long> {

    Optional<Section> findByJoinCode(String joinCode);

    boolean existsByJoinCode(String joinCode);

    boolean existsBySchoolYearAndGradeLevelIgnoreCaseAndNameIgnoreCase(String schoolYear, String gradeLevel, String name);

    List<Section> findAllByOrderByGradeLevelAscNameAsc();

    List<Section> findByAdviserId(Long adviserId);
}
