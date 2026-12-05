package edu.iiitb.esd.employee.employee;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EmployeeRepository extends JpaRepository<Employee, String> {

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndEmployeeIdNot(String email, String employeeId);

    @Query("select count(e) from Employee e where e.department.departmentId = :departmentId")
    long countInDepartment(@Param("departmentId") Integer departmentId);

    @EntityGraph(attributePaths = "department")
    List<Employee> findAllByOrderByEmployeeIdAsc();

    @EntityGraph(attributePaths = "department")
    @Query("""
            select e from Employee e
            where lower(e.firstName) like :pattern
               or lower(coalesce(e.lastName, '')) like :pattern
               or lower(e.employeeId) like :pattern
               or lower(e.email) like :pattern
               or lower(e.title) like :pattern
               or lower(e.department.name) like :pattern
            order by e.employeeId
            """)
    List<Employee> search(@Param("pattern") String pattern);

    /**
     * employee_id is the primary key, and JPA does not allow changing the @Id of a managed
     * entity, so a renamed ID is written with a native UPDATE. Pending changes are flushed
     * first and the persistence context is cleared afterwards.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "UPDATE employees SET employee_id = :newId WHERE employee_id = :oldId", nativeQuery = true)
    int changeEmployeeId(@Param("oldId") String oldId, @Param("newId") String newId);
}
