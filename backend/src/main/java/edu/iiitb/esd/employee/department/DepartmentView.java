package edu.iiitb.esd.employee.department;

import com.fasterxml.jackson.annotation.JsonProperty;

/** What the department drop-down needs: name, capacity and current headcount. */
public record DepartmentView(Integer departmentId, String name, Integer capacity, Long employeeCount) {

    @JsonProperty("seatsLeft")
    public long seatsLeft() {
        return Math.max(0, capacity - employeeCount);
    }
}
