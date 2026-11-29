package com.hospitalmanagement.doctor.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record DoctorAssignmentsUpdateRequest(
        @NotNull @Size(max = 100) List<Long> branchIds,
        @NotNull @Size(max = 100) List<Long> departmentIds
) {
}
