package com.igraded.todo;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TodoRepository extends JpaRepository<Todo, Long> {

    List<Todo> findByOwnerId(Long ownerId);

    Optional<Todo> findByIdAndOwnerId(Long id, Long ownerId);

    List<Todo> findByAssignedByOrderByCreatedAtDesc(Long assignedBy);

    List<Todo> findByAssignedByIsNotNullOrderByCreatedAtDesc();
}
