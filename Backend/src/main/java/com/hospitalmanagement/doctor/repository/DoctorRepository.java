package com.hospitalmanagement.doctor.repository;

import com.hospitalmanagement.doctor.model.DoctorAssignment;
import com.hospitalmanagement.doctor.model.DoctorMembership;
import com.hospitalmanagement.doctor.model.DoctorProfile;
import com.hospitalmanagement.util.UtcTimestamp;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class DoctorRepository {

    private static final RowMapper<DoctorProfile> PROFILE_ROW_MAPPER =
            (resultSet, rowNumber) -> new DoctorProfile(
                    resultSet.getLong("id"),
                    resultSet.getLong("membership_id"),
                    resultSet.getString("full_name"),
                    resultSet.getString("phone"),
                    resultSet.getString("qualifications"),
                    resultSet.getString("medical_registration_number"),
                    resultSet.getString("bio"),
                    resultSet.getString("created_at"),
                    resultSet.getString("updated_at")
            );

    private static final RowMapper<DoctorMembership> MEMBERSHIP_ROW_MAPPER =
            (resultSet, rowNumber) -> new DoctorMembership(
                    resultSet.getLong("membership_id"),
                    resultSet.getLong("user_id"),
                    resultSet.getLong("hospital_id"),
                    resultSet.getString("hospital_name"),
                    resultSet.getString("username"),
                    resultSet.getString("membership_status")
            );

    private static final RowMapper<DoctorAssignment> ASSIGNMENT_ROW_MAPPER =
            (resultSet, rowNumber) -> new DoctorAssignment(
                    resultSet.getLong("id"),
                    resultSet.getString("name"),
                    resultSet.getString("status")
            );

    private final JdbcTemplate jdbcTemplate;

    public DoctorRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<DoctorMembership> findActiveMembershipByUserId(long userId) {
        return jdbcTemplate.query(
                """
                SELECT memberships.id AS membership_id,
                       memberships.user_id,
                       memberships.hospital_id,
                       hospitals.name AS hospital_name,
                       users.username,
                       memberships.status AS membership_status
                FROM hospital_memberships memberships
                JOIN hospitals ON hospitals.id = memberships.hospital_id
                JOIN users ON users.id = memberships.user_id
                WHERE memberships.user_id = ?
                  AND memberships.role = 'DOCTOR'
                  AND memberships.status = 'ACTIVE'
                  AND hospitals.status = 'ACTIVE'
                """,
                MEMBERSHIP_ROW_MAPPER,
                userId
        ).stream().findFirst();
    }

    public Optional<DoctorMembership> findActiveMembership(
            long userId,
            long hospitalId
    ) {
        return jdbcTemplate.query(
                """
                SELECT memberships.id AS membership_id,
                       memberships.user_id,
                       memberships.hospital_id,
                       hospitals.name AS hospital_name,
                       users.username,
                       memberships.status AS membership_status
                FROM hospital_memberships memberships
                JOIN hospitals ON hospitals.id = memberships.hospital_id
                JOIN users ON users.id = memberships.user_id
                WHERE memberships.user_id = ?
                  AND memberships.hospital_id = ?
                  AND memberships.role = 'DOCTOR'
                  AND memberships.status = 'ACTIVE'
                  AND hospitals.status = 'ACTIVE'
                """,
                MEMBERSHIP_ROW_MAPPER,
                userId,
                hospitalId
        ).stream().findFirst();
    }

    public List<DoctorMembership> findActiveMembershipsByHospitalId(long hospitalId) {
        return jdbcTemplate.query(
                """
                SELECT memberships.id AS membership_id,
                       memberships.user_id,
                       memberships.hospital_id,
                       hospitals.name AS hospital_name,
                       users.username,
                       memberships.status AS membership_status
                FROM hospital_memberships memberships
                JOIN hospitals ON hospitals.id = memberships.hospital_id
                JOIN users ON users.id = memberships.user_id
                WHERE memberships.hospital_id = ?
                  AND memberships.role = 'DOCTOR'
                  AND memberships.status = 'ACTIVE'
                ORDER BY lower(users.username), users.id
                """,
                MEMBERSHIP_ROW_MAPPER,
                hospitalId
        );
    }

    public Optional<DoctorProfile> findProfileByMembershipId(long membershipId) {
        return jdbcTemplate.query(
                """
                SELECT id, membership_id, full_name, phone, qualifications,
                       medical_registration_number, bio, created_at, updated_at
                FROM doctor_profiles
                WHERE membership_id = ?
                """,
                PROFILE_ROW_MAPPER,
                membershipId
        ).stream().findFirst();
    }

    public DoctorProfile saveProfile(
            long membershipId,
            String fullName,
            String phone,
            String qualifications,
            String medicalRegistrationNumber,
            String bio
    ) {
        return jdbcTemplate.query(
                """
                INSERT INTO doctor_profiles (
                    membership_id, full_name, phone, qualifications,
                    medical_registration_number, bio
                )
                VALUES (?, ?, ?, ?, ?, ?)
                ON CONFLICT (membership_id)
                DO UPDATE SET
                    full_name = excluded.full_name,
                    phone = excluded.phone,
                    qualifications = excluded.qualifications,
                    medical_registration_number = excluded.medical_registration_number,
                    bio = excluded.bio,
                    updated_at = ?
                RETURNING id, membership_id, full_name, phone, qualifications,
                          medical_registration_number, bio, created_at, updated_at
                """,
                PROFILE_ROW_MAPPER,
                membershipId,
                fullName,
                phone,
                qualifications,
                medicalRegistrationNumber,
                bio,
                UtcTimestamp.now()
        ).stream().findFirst().orElseThrow(() ->
                new IllegalStateException("The doctor profile could not be saved."));
    }

    public List<DoctorAssignment> findBranchesByProfileId(long profileId) {
        return jdbcTemplate.query(
                """
                SELECT branches.id, branches.name, branches.status
                FROM doctor_branch_assignments assignments
                JOIN branches ON branches.id = assignments.branch_id
                WHERE assignments.doctor_profile_id = ?
                ORDER BY lower(branches.name), branches.id
                """,
                ASSIGNMENT_ROW_MAPPER,
                profileId
        );
    }

    public List<DoctorAssignment> findDepartmentsByProfileId(long profileId) {
        return jdbcTemplate.query(
                """
                SELECT departments.id, departments.name, departments.status
                FROM doctor_department_assignments assignments
                JOIN departments ON departments.id = assignments.department_id
                WHERE assignments.doctor_profile_id = ?
                ORDER BY lower(departments.name), departments.id
                """,
                ASSIGNMENT_ROW_MAPPER,
                profileId
        );
    }

    public void replaceBranchAssignments(long profileId, List<Long> branchIds) {
        jdbcTemplate.update(
                "DELETE FROM doctor_branch_assignments WHERE doctor_profile_id = ?",
                profileId
        );
        for (Long branchId : branchIds) {
            jdbcTemplate.update(
                    """
                    INSERT INTO doctor_branch_assignments (doctor_profile_id, branch_id)
                    VALUES (?, ?)
                    """,
                    profileId,
                    branchId
            );
        }
    }

    public void replaceDepartmentAssignments(long profileId, List<Long> departmentIds) {
        jdbcTemplate.update(
                "DELETE FROM doctor_department_assignments WHERE doctor_profile_id = ?",
                profileId
        );
        for (Long departmentId : departmentIds) {
            jdbcTemplate.update(
                    """
                    INSERT INTO doctor_department_assignments (doctor_profile_id, department_id)
                    VALUES (?, ?)
                    """,
                    profileId,
                    departmentId
            );
        }
    }
}
