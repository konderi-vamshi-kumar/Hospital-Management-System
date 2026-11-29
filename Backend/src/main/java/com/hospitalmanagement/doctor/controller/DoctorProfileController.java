package com.hospitalmanagement.doctor.controller;

import com.hospitalmanagement.doctor.dto.DoctorProfileResponse;
import com.hospitalmanagement.doctor.dto.DoctorProfileUpdateRequest;
import com.hospitalmanagement.doctor.service.DoctorProfileService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/doctor")
@PreAuthorize("@hospitalAccessService.hasActiveDoctorMembership(authentication.name)")
public class DoctorProfileController {

    private final DoctorProfileService doctorProfileService;

    public DoctorProfileController(DoctorProfileService doctorProfileService) {
        this.doctorProfileService = doctorProfileService;
    }

    @GetMapping("/profile")
    public DoctorProfileResponse getMyProfile(Authentication authentication) {
        return doctorProfileService.getMyProfile(authentication.getName());
    }

    @PutMapping("/profile")
    public DoctorProfileResponse saveMyProfile(
            Authentication authentication,
            @Valid @RequestBody DoctorProfileUpdateRequest request
    ) {
        return doctorProfileService.saveMyProfile(authentication.getName(), request);
    }
}
