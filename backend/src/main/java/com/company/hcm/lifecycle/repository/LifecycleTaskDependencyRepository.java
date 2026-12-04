package com.company.hcm.lifecycle.repository;

import com.company.hcm.lifecycle.entity.LifecycleTaskDependency;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LifecycleTaskDependencyRepository extends JpaRepository<LifecycleTaskDependency, String> {
    List<LifecycleTaskDependency> findByTaskId(String taskId);
    List<LifecycleTaskDependency> findByDependsOnTaskId(String dependsOnTaskId);
    List<LifecycleTaskDependency> findByTaskIdIn(List<String> taskIds);
    boolean existsByTaskIdAndDependsOnTaskId(String taskId, String dependsOnTaskId);
}
