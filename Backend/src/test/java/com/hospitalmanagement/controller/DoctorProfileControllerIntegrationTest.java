package com.hospitalmanagement.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hospitalmanagement.branch.repository.BranchRepository;
import com.hospitalmanagement.department.repository.DepartmentRepository;
import com.hospitalmanagement.hospital.model.Hospital;
import com.hospitalmanagement.hospital.repository.HospitalRepository;
import com.hospitalmanagement.membership.dto.StaffInvitationCreateRequest;
import com.hospitalmanagement.membership.repository.HospitalMembershipRepository;
import com.hospitalmanagement.membership.service.StaffInvitationService;
import com.hospitalmanagement.repository.UserRepository;
import com.hospitalmanagement.service.AuthService;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:sqlite:file:doctor-profile-test?mode=memory&cache=shared",
        "spring.datasource.hikari.maximum-pool-size=1",
        "spring.datasource.hikari.minimum-idle=1"
})
class DoctorProfileControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AuthService authService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private HospitalRepository hospitalRepository;

    @Autowired
    private HospitalMembershipRepository membershipRepository;

    @Autowired
    private BranchRepository branchRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private StaffInvitationService staffInvitationService;

    @Test
    void doctorCanCreateAndReadProfileAndAdminCanAssignOnlySameHospitalResources()
            throws Exception {
        var fixture = createFixture();
        var doctor = user(fixture.doctorUsername()).roles("PATIENT");
        var admin = user(fixture.adminUsername()).roles("PATIENT");

        mockMvc.perform(get("/api/doctor/profile").with(doctor))
                .andExpect(status().isNotFound());

        mockMvc.perform(put("/api/doctor/profile")
                        .with(doctor)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(profileRequest())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Asha Rao"))
                .andExpect(jsonPath("$.hospitalName").value(fixture.hospital().name()))
                .andExpect(jsonPath("$.branches.length()").value(0));

        mockMvc.perform(get("/api/hospital-admin/hospitals/"
                                + fixture.hospital().id() + "/doctors")
                        .with(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].profile.fullName").value("Asha Rao"));

        mockMvc.perform(put("/api/hospital-admin/hospitals/"
                                + fixture.hospital().id() + "/doctors/"
                                + fixture.doctorId() + "/assignments")
                        .with(admin)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "branchIds", java.util.List.of(fixture.branchId()),
                                "departmentIds", java.util.List.of(fixture.departmentId())
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.branches[0].name").value("North Clinic"))
                .andExpect(jsonPath("$.departments[0].name").value("Cardiology"));

        mockMvc.perform(get("/api/doctor/profile").with(doctor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.branches[0].id").value(fixture.branchId()))
                .andExpect(jsonPath("$.departments[0].id").value(fixture.departmentId()));

        mockMvc.perform(put("/api/hospital-admin/hospitals/"
                                + fixture.hospital().id() + "/doctors/"
                                + fixture.doctorId() + "/profile")
                        .with(admin)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "fullName", "Asha R.",
                                "qualifications", "MBBS, MD",
                                "medicalRegistrationNumber", "REG-123"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Asha R."));

        mockMvc.perform(put("/api/hospital-admin/hospitals/"
                                + fixture.hospital().id() + "/doctors/"
                                + fixture.doctorId() + "/assignments")
                        .with(admin)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "branchIds", java.util.List.of(fixture.otherBranchId()),
                                "departmentIds", java.util.List.of()
                        ))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void doctorCannotReadOrUpdateWithoutActiveDoctorMembership() throws Exception {
        String username = "patient_" + UUID.randomUUID().toString().replace("-", "")
                .substring(0, 20);
        authService.signUp(username, "learning123");
        var patient = user(username).roles("PATIENT");

        mockMvc.perform(get("/api/doctor/profile").with(patient))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/doctor/profile")
                        .with(patient)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(profileRequest())))
                .andExpect(status().isForbidden());
    }

    @Test
    void doctorMembershipCannotBeAcceptedForASecondHospital() throws Exception {
        String doctorUsername = "doctor_"
                + UUID.randomUUID().toString().replace("-", "").substring(0, 20);
        var doctor = authService.signUp(doctorUsername, "learning123");
        Hospital firstHospital = hospitalRepository.insert("First " + UUID.randomUUID());
        Hospital secondHospital = hospitalRepository.insert("Second " + UUID.randomUUID());
        userRepository.activateHospitalMembership(
                doctor.id(),
                firstHospital.id(),
                "DOCTOR"
        );

        String adminUsername = "admin_"
                + UUID.randomUUID().toString().replace("-", "").substring(0, 20);
        var admin = authService.signUp(adminUsername, "learning123");
        membershipRepository.assignAdministrator(
                admin.id(),
                secondHospital.id(),
                adminUsername
        );
        var invitation = staffInvitationService.createInvitation(
                secondHospital.id(),
                adminUsername,
                new StaffInvitationCreateRequest("DOCTOR")
        );

        mockMvc.perform(post("/api/invitations/accept")
                        .with(user(doctorUsername).roles("PATIENT"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("inviteCode", invitation.inviteCode()))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("A doctor account can belong to only one hospital."));
    }

    private DoctorFixture createFixture() {
        String adminUsername = "admin_"
                + UUID.randomUUID().toString().replace("-", "").substring(0, 20);
        var admin = authService.signUp(adminUsername, "learning123");
        Hospital hospital = hospitalRepository.insert("Doctor Hospital " + UUID.randomUUID());
        membershipRepository.assignAdministrator(admin.id(), hospital.id(), adminUsername);

        String doctorUsername = "doctor_"
                + UUID.randomUUID().toString().replace("-", "").substring(0, 20);
        var doctor = authService.signUp(doctorUsername, "learning123");
        userRepository.activateHospitalMembership(doctor.id(), hospital.id(), "DOCTOR");

        var branch = branchRepository.insert(
                hospital.id(),
                "North Clinic",
                "10 Main Road",
                null
        ).orElseThrow();
        var department = departmentRepository.insert(
                hospital.id(),
                "Cardiology",
                "Heart care"
        ).orElseThrow();

        Hospital otherHospital = hospitalRepository.insert("Other Hospital " + UUID.randomUUID());
        var otherBranch = branchRepository.insert(
                otherHospital.id(),
                "External Clinic",
                "20 Side Road",
                null
        ).orElseThrow();

        return new DoctorFixture(
                adminUsername,
                doctorUsername,
                doctor.id(),
                hospital,
                branch.id(),
                department.id(),
                otherBranch.id()
        );
    }

    private Map<String, String> profileRequest() {
        return Map.of(
                "fullName", "Asha Rao",
                "qualifications", "MBBS, MD",
                "medicalRegistrationNumber", "REG-123"
        );
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }

    private record DoctorFixture(
            String adminUsername,
            String doctorUsername,
            long doctorId,
            Hospital hospital,
            long branchId,
            long departmentId,
            long otherBranchId
    ) {
    }
}
