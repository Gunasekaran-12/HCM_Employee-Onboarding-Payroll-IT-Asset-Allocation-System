package com.company.hcm.employee.repository;

import com.company.hcm.employee.entity.Employee;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EmployeeRepository extends JpaRepository<Employee, String> {

    @EntityGraph(attributePaths = {"department", "designation"})
    Optional<Employee> findById(String id);

    @EntityGraph(attributePaths = {"department", "designation"})
    Optional<Employee> findByEmailIgnoreCase(String email);

    @EntityGraph(attributePaths = {"department", "designation"})
    Optional<Employee> findByUserId(String userId);

    boolean existsByEmailIgnoreCase(String email);
    boolean existsByEmployeeCodeIgnoreCase(String employeeCode);

    @EntityGraph(attributePaths = {"department", "designation"})
    @Query("SELECT e FROM Employee e WHERE " +
           "(:search IS NULL OR LOWER(e.firstName) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "OR LOWER(e.lastName) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "OR LOWER(e.email) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "OR LOWER(e.employeeCode) LIKE LOWER(CONCAT('%', :search, '%'))) AND " +
           "(:department IS NULL OR LOWER(e.department.name) = LOWER(:department) OR e.department.id = :department) AND " +
           "(:designation IS NULL OR LOWER(e.designation.title) = LOWER(:designation) OR e.designation.id = :designation) AND " +
           "(:status IS NULL OR e.status = :status)")
    Page<Employee> findWithFilters(
            @Param("search") String search,
            @Param("department") String department,
            @Param("designation") String designation,
            @Param("status") String status,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"department", "designation"})
    List<Employee> findByStatusIn(List<String> statuses);

    long countByStatus(String status);

    @Query("SELECT e.department.name, COUNT(e) FROM Employee e GROUP BY e.department.name")
    List<Object[]> countByDepartmentGrouped();
}
