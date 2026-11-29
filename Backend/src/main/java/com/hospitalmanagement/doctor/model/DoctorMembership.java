package com.hospitalmanagement.doctor.model;

public record DoctorMembership(
        long membershipId,
        long userId,
        long hospitalId,
        String hospitalName,
        String username,
        String status
) {
}
