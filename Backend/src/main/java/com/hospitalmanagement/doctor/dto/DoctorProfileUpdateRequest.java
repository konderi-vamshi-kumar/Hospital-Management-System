package com.hospitalmanagement.doctor.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DoctorProfileUpdateRequest(
        @NotBlank @Size(max = 120) String fullName,
        @Size(max = 30) String phone,
        @NotBlank @Size(max = 200) String qualifications,
        @NotBlank @Size(max = 60) String medicalRegistrationNumber,
        @Size(max = 1000) String bio
) {
}
