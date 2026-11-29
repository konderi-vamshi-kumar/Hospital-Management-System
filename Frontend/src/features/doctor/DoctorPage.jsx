import { useEffect, useState } from "react";
import AuthCard from "../../components/AuthCard.jsx";
import {
  getMyDoctorProfile,
  saveMyDoctorProfile,
} from "../../services/hospitalAdminApi.js";

const EMPTY_PROFILE = {
  fullName: "",
  phone: "",
  qualifications: "",
  medicalRegistrationNumber: "",
  bio: "",
};

function AssignmentList({ title, items }) {
  return (
    <section className="platform-card">
      <h3>{title}</h3>
      {items.length === 0 ? (
        <p className="platform-empty">No assignments yet.</p>
      ) : (
        <ul className="platform-list">
          {items.map((item) => (
            <li className="resource-list-item" key={item.id}>
              <span>{item.name}</span>
              <span className="status-badge">{item.status}</span>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}

function DoctorPage({ currentUser, notice, noticeIsError, onSignOut }) {
  const [profile, setProfile] = useState(null);
  const [form, setForm] = useState(EMPTY_PROFILE);
  const [isLoading, setIsLoading] = useState(true);
  const [isSaving, setIsSaving] = useState(false);
  const [errorMessage, setErrorMessage] = useState("");
  const [successMessage, setSuccessMessage] = useState("");

  useEffect(() => {
    let isMounted = true;
    getMyDoctorProfile()
      .then((doctorProfile) => {
        if (isMounted) {
          setProfile(doctorProfile);
          setForm({
            fullName: doctorProfile.fullName || "",
            phone: doctorProfile.phone || "",
            qualifications: doctorProfile.qualifications || "",
            medicalRegistrationNumber:
              doctorProfile.medicalRegistrationNumber || "",
            bio: doctorProfile.bio || "",
          });
        }
      })
      .catch((error) => {
        if (!isMounted) {
          return;
        }
        if (error.status !== 404) {
          setErrorMessage(error.message);
        }
      })
      .finally(() => {
        if (isMounted) {
          setIsLoading(false);
        }
      });

    return () => {
      isMounted = false;
    };
  }, []);

  async function handleSubmit(event) {
    event.preventDefault();
    setErrorMessage("");
    setSuccessMessage("");
    setIsSaving(true);
    try {
      const savedProfile = await saveMyDoctorProfile(form);
      setProfile(savedProfile);
      setForm({
        fullName: savedProfile.fullName || "",
        phone: savedProfile.phone || "",
        qualifications: savedProfile.qualifications || "",
        medicalRegistrationNumber:
          savedProfile.medicalRegistrationNumber || "",
        bio: savedProfile.bio || "",
      });
      setSuccessMessage("Your doctor profile has been saved.");
    } catch (error) {
      setErrorMessage(error.message);
    } finally {
      setIsSaving(false);
    }
  }

  function updateForm(field, value) {
    setForm((current) => ({ ...current, [field]: value }));
  }

  return (
    <section className="platform-page" aria-labelledby="doctor-title">
      <header className="platform-header">
        <div>
          <span className="eyebrow">DOCTOR PORTAL</span>
          <h2 id="doctor-title">Your profile</h2>
          <p className="form-description">
            Signed in as {currentUser.username}
            {profile?.hospitalName ? ` · ${profile.hospitalName}` : ""}
          </p>
        </div>
        <button className="secondary-button" type="button" onClick={onSignOut}>
          Sign out
        </button>
      </header>

      {notice && (
        <p
          className={`form-message ${noticeIsError ? "error-message" : "success-message"}`}
          role={noticeIsError ? "alert" : "status"}
        >
          {notice}
        </p>
      )}
      {errorMessage && (
        <p className="form-message error-message" role="alert">
          {errorMessage}
        </p>
      )}
      {successMessage && (
        <p className="form-message success-message" role="status">
          {successMessage}
        </p>
      )}

      {isLoading ? (
        <p role="status">Loading your doctor profile...</p>
      ) : (
        <div className="platform-grid">
          <section className="platform-card">
            <h3>{profile ? "Update your profile" : "Complete your profile"}</h3>
            <p className="form-description">
              Your hospital administrator can also help create or update these
              details. Your branch and department assignments are managed by
              the hospital.
            </p>
            <form className="platform-form" onSubmit={handleSubmit}>
              <label htmlFor="doctor-profile-full-name">Full name</label>
              <input
                id="doctor-profile-full-name"
                maxLength={120}
                required
                value={form.fullName}
                onChange={(event) => updateForm("fullName", event.target.value)}
              />
              <label htmlFor="doctor-profile-qualifications">
                Qualifications
              </label>
              <input
                id="doctor-profile-qualifications"
                maxLength={200}
                placeholder="e.g. MBBS, MD"
                required
                value={form.qualifications}
                onChange={(event) =>
                  updateForm("qualifications", event.target.value)
                }
              />
              <label htmlFor="doctor-profile-registration">
                Medical registration number
              </label>
              <input
                id="doctor-profile-registration"
                maxLength={60}
                required
                value={form.medicalRegistrationNumber}
                onChange={(event) =>
                  updateForm("medicalRegistrationNumber", event.target.value)
                }
              />
              <label htmlFor="doctor-profile-phone">Phone (optional)</label>
              <input
                id="doctor-profile-phone"
                maxLength={30}
                value={form.phone}
                onChange={(event) => updateForm("phone", event.target.value)}
              />
              <label htmlFor="doctor-profile-bio">About (optional)</label>
              <textarea
                id="doctor-profile-bio"
                maxLength={1000}
                rows={4}
                value={form.bio}
                onChange={(event) => updateForm("bio", event.target.value)}
              />
              <button
                className="primary-button"
                type="submit"
                disabled={isSaving}
              >
                {isSaving ? "Saving profile..." : "Save profile"}
              </button>
            </form>
          </section>

          <AssignmentList
            title="Assigned branches"
            items={profile?.branches || []}
          />
          <AssignmentList
            title="Assigned departments"
            items={profile?.departments || []}
          />

          <section className="platform-card">
            <h3>Appointments</h3>
            <p className="platform-empty">
              Appointment schedules will appear here after roster and booking
              features are implemented.
            </p>
          </section>
        </div>
      )}
    </section>
  );
}

export default DoctorPage;
