package com.company.hcm.department.repository;

import com.company.hcm.department.entity.Designation;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DesignationRepository extends JpaRepository<Designation, String> {
    Optional<Designation> findByTitleIgnoreCase(String title);
    Optional<Designation> findByCodeIgnoreCase(String code);

    @EntityGraph(attributePaths = {"department"})
    List<Designation> findByActiveTrueOrderByTitleAsc();

    @EntityGraph(attributePaths = {"department"})
    List<Designation> findByDepartmentIdAndActiveTrueOrderByTitleAsc(String departmentId);
}
