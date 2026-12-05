package edu.iiitb.esd.employee.department;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DepartmentRepository extends JpaRepository<Department, Integer> {

    /**
     * SELECT ... FOR UPDATE on one Departments row. Concurrent registrations into the same
     * department wait here, so the capacity check can't be beaten by a race.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from Department d where d.departmentId = :departmentId")
    Optional<Department> findByIdForUpdate(@Param("departmentId") Integer departmentId);

    @Query("""
            select new edu.iiitb.esd.employee.department.DepartmentView(
                d.departmentId, d.name, d.capacity, count(e.employeeId))
            from Department d left join Employee e on e.department = d
            group by d.departmentId, d.name, d.capacity
            order by d.name
            """)
    List<DepartmentView> findAllWithHeadcount();
}
