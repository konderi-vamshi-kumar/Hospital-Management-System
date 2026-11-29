package com.hospitalmanagement.doctor.service;

import com.hospitalmanagement.branch.repository.BranchRepository;
import com.hospitalmanagement.department.repository.DepartmentRepository;
import com.hospitalmanagement.doctor.dto.DoctorAssignmentResponse;
import com.hospitalmanagement.doctor.dto.DoctorAssignmentsUpdateRequest;
import com.hospitalmanagement.doctor.dto.DoctorProfileResponse;
import com.hospitalmanagement.doctor.dto.DoctorProfileUpdateRequest;
import com.hospitalmanagement.doctor.dto.HospitalDoctorResponse;
import com.hospitalmanagement.doctor.model.DoctorMembership;
import com.hospitalmanagement.doctor.model.DoctorProfile;
import com.hospitalmanagement.doctor.repository.DoctorRepository;
import com.hospitalmanagement.exception.InvalidInputException;
import com.hospitalmanagement.exception.ResourceNotFoundException;
import com.hospitalmanagement.repository.UserRepository;
import java.util.HashSet;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DoctorProfileService {

    private final DoctorRepository doctorRepository;
    private final UserRepository userRepository;
    private final BranchRepository branchRepository;
    private final DepartmentRepository departmentRepository;

    public DoctorProfileService(
            DoctorRepository doctorRepository,
            UserRepository userRepository,
            BranchRepository branchRepository,
            DepartmentRepository departmentRepository
    ) {
        this.doctorRepository = doctorRepository;
        this.userRepository = userRepository;
        this.branchRepository = branchRepository;
        this.departmentRepository = departmentRepository;
    }

    @Transactional(readOnly = true)
    public DoctorProfileResponse getMyProfile(String username) {
        DoctorMembership membership = requireDoctorMembership(username);
        DoctorProfile profile = doctorRepository
                .findProfileByMembershipId(membership.membershipId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Your doctor profile has not been created yet."
                ));
        return toResponse(membership, profile);
    }

    @Transactional
    public DoctorProfileResponse saveMyProfile(
            String username,
            DoctorProfileUpdateRequest request
    ) {
        return saveProfile(requireDoctorMembership(username), request);
    }

    @Transactional(readOnly = true)
    public List<HospitalDoctorResponse> listDoctors(long hospitalId) {
        return doctorRepository.findActiveMembershipsByHospitalId(hospitalId).stream()
                .map(membership -> doctorRepository
                        .findProfileByMembershipId(membership.membershipId())
                        .map(profile -> new HospitalDoctorResponse(
                                membership.userId(),
                                hospitalId,
                                membership.hospitalName(),
                                membership.username(),
                                membership.status(),
                                toResponse(membership, profile)
                        ))
                        .orElseGet(() -> new HospitalDoctorResponse(
                                membership.userId(),
                                hospitalId,
                                membership.hospitalName(),
                                membership.username(),
                                membership.status(),
                                null
                        )))
                .toList();
    }

    @Transactional
    public DoctorProfileResponse saveDoctorProfile(
            long hospitalId,
            long doctorUserId,
            DoctorProfileUpdateRequest request
    ) {
        DoctorMembership membership = doctorRepository
                .findActiveMembership(doctorUserId, hospitalId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Active doctor membership not found in this hospital."
                ));
        return saveProfile(membership, request);
    }

    @Transactional
    public DoctorProfileResponse updateAssignments(
            long hospitalId,
            long doctorUserId,
            DoctorAssignmentsUpdateRequest request
    ) {
        DoctorMembership membership = doctorRepository
                .findActiveMembership(doctorUserId, hospitalId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Active doctor membership not found in this hospital."
                ));
        DoctorProfile profile = doctorRepository
                .findProfileByMembershipId(membership.membershipId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Create the doctor's profile before assigning locations and departments."
                ));

        List<Long> branchIds = validateIds(request.branchIds(), "branch");
        List<Long> departmentIds = validateIds(request.departmentIds(), "department");
        for (Long branchId : branchIds) {
            branchRepository.findByIdAndHospitalId(branchId, hospitalId)
                    .filter(branch -> branch.status().equals("ACTIVE"))
                    .orElseThrow(() -> new InvalidInputException(
                            "Every assigned branch must be active and belong to this hospital."
                    ));
        }
        for (Long departmentId : departmentIds) {
            departmentRepository.findByIdAndHospitalId(departmentId, hospitalId)
                    .filter(department -> department.status().equals("ACTIVE"))
                    .orElseThrow(() -> new InvalidInputException(
                            "Every assigned department must be active and belong to this hospital."
                    ));
        }

        doctorRepository.replaceBranchAssignments(profile.id(), branchIds);
        doctorRepository.replaceDepartmentAssignments(profile.id(), departmentIds);
        return toResponse(membership, profile);
    }

    private DoctorProfileResponse saveProfile(
            DoctorMembership membership,
            DoctorProfileUpdateRequest request
    ) {
        DoctorProfile profile = doctorRepository.saveProfile(
                membership.membershipId(),
                request.fullName().trim(),
                cleanOptional(request.phone()),
                request.qualifications().trim(),
                request.medicalRegistrationNumber().trim(),
                cleanOptional(request.bio())
        );
        return toResponse(membership, profile);
    }

    private DoctorMembership requireDoctorMembership(String username) {
        var user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "The signed-in account could not be found."
                ));
        return doctorRepository.findActiveMembershipByUserId(user.id())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No active doctor membership was found for this account."
                ));
    }

    private List<Long> validateIds(List<Long> ids, String resourceName) {
        if (ids.stream().anyMatch(id -> id == null || id <= 0)) {
            throw new InvalidInputException(
                    "Assigned " + resourceName + " identifiers must be positive."
            );
        }
        if (new HashSet<>(ids).size() != ids.size()) {
            throw new InvalidInputException(
                    "An assigned " + resourceName + " cannot be selected more than once."
            );
        }
        return ids;
    }

    private String cleanOptional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private DoctorProfileResponse toResponse(
            DoctorMembership membership,
            DoctorProfile profile
    ) {
        return new DoctorProfileResponse(
                membership.userId(),
                membership.hospitalId(),
                membership.hospitalName(),
                membership.username(),
                profile.fullName(),
                profile.phone(),
                profile.qualifications(),
                profile.medicalRegistrationNumber(),
                profile.bio(),
                doctorRepository.findBranchesByProfileId(profile.id()).stream()
                        .map(item -> new DoctorAssignmentResponse(
                                item.id(),
                                item.name(),
                                item.status()
                        ))
                        .toList(),
                doctorRepository.findDepartmentsByProfileId(profile.id()).stream()
                        .map(item -> new DoctorAssignmentResponse(
                                item.id(),
                                item.name(),
                                item.status()
                        ))
                        .toList()
        );
    }
}
