package com.hospitalmanagement.doctor.model;

public record DoctorProfile(
        long id,
        long membershipId,
        String fullName,
        String phone,
        String qualifications,
        String medicalRegistrationNumber,
        String bio,
        String createdAt,
        String updatedAt
) {
}
