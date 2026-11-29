import { useEffect, useState } from "react";
import {
  listHospitalDoctors,
  saveDoctorAssignments,
  saveHospitalDoctorProfile,
} from "../../services/hospitalAdminApi.js";

function DoctorProfileForm({ doctor, hospitalId, onSaved, onError }) {
  const profile = doctor.profile;
  const [isSaving, setIsSaving] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    onError("");
    setIsSaving(true);
    try {
      const savedProfile = await saveHospitalDoctorProfile(
        hospitalId,
        doctor.userId,
        {
          fullName: form.get("fullName"),
          phone: form.get("phone"),
          qualifications: form.get("qualifications"),
          medicalRegistrationNumber: form.get("medicalRegistrationNumber"),
          bio: form.get("bio"),
        },
      );
      onSaved(savedProfile);
    } catch (error) {
      onError(error.message);
    } finally {
      setIsSaving(false);
    }
  }

  return (
    <details className="resource-editor">
      <summary className="secondary-button">
        {profile ? "Edit doctor profile" : "Create doctor profile"}
      </summary>
      <form className="platform-form" onSubmit={handleSubmit}>
        <label htmlFor={`doctor-fullname-${doctor.userId}`}>Full name</label>
        <input
          id={`doctor-fullname-${doctor.userId}`}
          defaultValue={profile?.fullName || ""}
          key={`${doctor.userId}-${profile?.fullName || ""}`}
          maxLength={120}
          name="fullName"
          required
        />
        <label htmlFor={`doctor-qualification-${doctor.userId}`}>
          Qualifications
        </label>
        <input
          id={`doctor-qualification-${doctor.userId}`}
          defaultValue={profile?.qualifications || ""}
          key={`${doctor.userId}-${profile?.qualifications || ""}`}
          maxLength={200}
          name="qualifications"
          placeholder="e.g. MBBS, MD"
          required
        />
        <label htmlFor={`doctor-registration-${doctor.userId}`}>
          Medical registration number
        </label>
        <input
          id={`doctor-registration-${doctor.userId}`}
          defaultValue={profile?.medicalRegistrationNumber || ""}
          key={`${doctor.userId}-${profile?.medicalRegistrationNumber || ""}`}
          maxLength={60}
          name="medicalRegistrationNumber"
          required
        />
        <label htmlFor={`doctor-phone-${doctor.userId}`}>Phone (optional)</label>
        <input
          id={`doctor-phone-${doctor.userId}`}
          defaultValue={profile?.phone || ""}
          key={`${doctor.userId}-${profile?.phone || ""}`}
          maxLength={30}
          name="phone"
        />
        <label htmlFor={`doctor-bio-${doctor.userId}`}>About (optional)</label>
        <textarea
          id={`doctor-bio-${doctor.userId}`}
          defaultValue={profile?.bio || ""}
          key={`${doctor.userId}-${profile?.bio || ""}`}
          maxLength={1000}
          name="bio"
          rows={3}
        />
        <button
          className="primary-button"
          type="submit"
          disabled={isSaving}
        >
          {isSaving ? "Saving profile..." : "Save doctor profile"}
        </button>
      </form>
    </details>
  );
}

function DoctorAssignmentsForm({
  doctor,
  hospitalId,
  branches,
  departments,
  onSaved,
  onError,
}) {
  const [isSaving, setIsSaving] = useState(false);
  const assignedBranchIds = new Set(
    (doctor.profile?.branches || []).map((branch) => String(branch.id)),
  );
  const assignedDepartmentIds = new Set(
    (doctor.profile?.departments || []).map((department) =>
      String(department.id),
    ),
  );

  async function handleSubmit(event) {
    event.preventDefault();
    const form = event.currentTarget;
    const branchIds = Array.from(
      form.querySelectorAll(`[name="branches-${doctor.userId}"]:checked`),
      (input) => Number(input.value),
    );
    const departmentIds = Array.from(
      form.querySelectorAll(`[name="departments-${doctor.userId}"]:checked`),
      (input) => Number(input.value),
    );
    onError("");
    setIsSaving(true);
    try {
      const updatedProfile = await saveDoctorAssignments(
        hospitalId,
        doctor.userId,
        { branchIds, departmentIds },
      );
      onSaved(updatedProfile);
    } catch (error) {
      onError(error.message);
    } finally {
      setIsSaving(false);
    }
  }

  if (!doctor.profile) {
    return (
      <p className="platform-empty">
        Create the doctor profile before assigning branches and departments.
      </p>
    );
  }

  return (
    <details className="resource-editor">
      <summary className="secondary-button">Assign branches/departments</summary>
      <form className="platform-form assignment-checkbox-form" onSubmit={handleSubmit}>
        <fieldset>
          <legend>Active branches</legend>
          {branches.filter((branch) => branch.status === "ACTIVE").length === 0
            ? <p className="platform-empty">No active branches.</p>
            : branches
                .filter((branch) => branch.status === "ACTIVE")
                .map((branch) => (
                  <label className="assignment-option" key={branch.id}>
                    <input
                      type="checkbox"
                      name={`branches-${doctor.userId}`}
                      value={branch.id}
                      defaultChecked={assignedBranchIds.has(String(branch.id))}
                    />
                    {branch.name}
                  </label>
                ))}
        </fieldset>
        <fieldset>
          <legend>Active departments</legend>
          {departments.filter((department) => department.status === "ACTIVE").length === 0
            ? <p className="platform-empty">No active departments.</p>
            : departments
                .filter((department) => department.status === "ACTIVE")
                .map((department) => (
                  <label className="assignment-option" key={department.id}>
                    <input
                      type="checkbox"
                      name={`departments-${doctor.userId}`}
                      value={department.id}
                      defaultChecked={assignedDepartmentIds.has(
                        String(department.id),
                      )}
                    />
                    {department.name}
                  </label>
                ))}
        </fieldset>
        <button
          className="primary-button"
          type="submit"
          disabled={isSaving}
        >
          {isSaving ? "Saving assignments..." : "Save assignments"}
        </button>
      </form>
    </details>
  );
}

function HospitalDoctorsPanel({ hospitalId, branches, departments }) {
  const [doctors, setDoctors] = useState([]);
  const [errorMessage, setErrorMessage] = useState("");
  const [notice, setNotice] = useState("");

  useEffect(() => {
    let isMounted = true;
    listHospitalDoctors(hospitalId)
      .then((items) => {
        if (isMounted) {
          setDoctors(items);
        }
      })
      .catch((error) => {
        if (isMounted) {
          setErrorMessage(error.message);
        }
      });
    return () => {
      isMounted = false;
    };
  }, [hospitalId]);

  function handleProfileSaved(userId, profile) {
    setDoctors((items) =>
      items.map((doctor) =>
        doctor.userId === userId ? { ...doctor, profile } : doctor,
      ),
    );
    setNotice("Doctor profile saved.");
  }

  return (
    <section className="platform-card doctor-management-card">
      <h3>Doctors</h3>
      <p className="form-description">
        Doctors must accept a hospital invitation before they appear here.
        Profiles can be completed by the doctor or hospital admin.
      </p>
      {errorMessage && (
        <p className="form-message error-message" role="alert">
          {errorMessage}
        </p>
      )}
      {notice && (
        <p className="form-message success-message" role="status">
          {notice}
        </p>
      )}
      {doctors.length === 0 ? (
        <p className="platform-empty">No active doctors in this hospital.</p>
      ) : (
        <ul className="doctor-list">
          {doctors.map((doctor) => (
            <li className="doctor-list-item" key={doctor.userId}>
              <div className="hospital-summary">
                <div>
                  <strong>{doctor.profile?.fullName || doctor.username}</strong>
                  <p className="platform-empty">
                    {doctor.profile
                      ? `${doctor.profile.qualifications} · ${doctor.username}`
                      : `Profile not completed · ${doctor.username}`}
                  </p>
                </div>
                <span className="status-badge">ACTIVE</span>
              </div>
              <DoctorProfileForm
                doctor={doctor}
                hospitalId={hospitalId}
                onError={(message) => {
                  setErrorMessage(message);
                }}
                onSaved={(profile) => handleProfileSaved(doctor.userId, profile)}
              />
              <DoctorAssignmentsForm
                key={`${doctor.userId}-${(doctor.profile?.branches || [])
                  .map((branch) => branch.id)
                  .join(",")}-${(doctor.profile?.departments || [])
                  .map((department) => department.id)
                  .join(",")}`}
                doctor={doctor}
                hospitalId={hospitalId}
                branches={branches}
                departments={departments}
                onError={(message) => {
                  setErrorMessage(message);
                }}
                onSaved={(profile) => {
                  handleProfileSaved(doctor.userId, profile);
                  setNotice("Doctor assignments saved.");
                }}
              />
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}

export default HospitalDoctorsPanel;
