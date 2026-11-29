package com.hospitalmanagement.doctor.dto;

public record HospitalDoctorResponse(
        long userId,
        long hospitalId,
        String hospitalName,
        String username,
        String membershipStatus,
        DoctorProfileResponse profile
) {
}
