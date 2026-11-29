package com.hospitalmanagement.doctor.dto;

import java.util.List;

public record DoctorProfileResponse(
        long userId,
        long hospitalId,
        String hospitalName,
        String username,
        String fullName,
        String phone,
        String qualifications,
        String medicalRegistrationNumber,
        String bio,
        List<DoctorAssignmentResponse> branches,
        List<DoctorAssignmentResponse> departments
) {
}
