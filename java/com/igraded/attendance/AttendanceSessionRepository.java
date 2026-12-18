package com.igraded.attendance;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AttendanceSessionRepository extends JpaRepository<AttendanceSession, Long> {

    List<AttendanceSession> findTop30ByClassIdOrderByOpenedAtDesc(Long classId);

    Optional<AttendanceSession> findFirstByClassIdAndClosedAtIsNullOrderByOpenedAtDesc(Long classId);
}
