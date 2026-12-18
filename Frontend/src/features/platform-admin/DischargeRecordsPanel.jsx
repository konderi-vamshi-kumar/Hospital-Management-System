import { Fragment, useEffect, useState } from "react";
import {
  createDischarge,
  listManagedDischarges,
  updateDischarge,
} from "../../services/dischargeApi.js";

const EMPTY_RECORD = {
  ipid: "",
  patientName: "",
  admissionDate: "",
  dischargeDate: "",
  diagnosis: "",
  dischargeSummary: "",
  medications: "",
  followUpInstructions: "",
  customFields: [],
};

const CUSTOM_FIELD_NAME_PATTERN = "[A-Za-z][A-Za-z0-9 _\\x2d]*";
const IPID_PATTERN = "[A-Za-z0-9][A-Za-z0-9._\\x2d]*";

function DischargeRecordsPanel() {
  const [records, setRecords] = useState([]);
  const [form, setForm] = useState(EMPTY_RECORD);
  const [editingIpid, setEditingIpid] = useState("");
  const [isLoading, setIsLoading] = useState(true);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [errorMessage, setErrorMessage] = useState("");
  const [notice, setNotice] = useState("");
  const customFieldRows = Array.isArray(form.customFields)
    ? form.customFields
    : [];

  useEffect(() => {
    let isMounted = true;
    listManagedDischarges()
      .then((items) => {
        if (isMounted) {
          setRecords(items);
        }
      })
      .catch((error) => {
        if (isMounted) {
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

  function startEditing(record) {
    setEditingIpid(record.ipid);
    setForm({
      ipid: record.ipid,
      patientName: record.patientName,
      admissionDate: record.admissionDate,
      dischargeDate: record.dischargeDate,
      diagnosis: record.diagnosis,
      dischargeSummary: record.dischargeSummary,
      medications: record.medications,
      followUpInstructions: record.followUpInstructions,
      customFields: Object.entries(record.customFields || {}).map(
        ([name, value]) => ({ name, value }),
      ),
    });
    setErrorMessage("");
    setNotice("");
  }

  function cancelEditing() {
    setEditingIpid("");
    setForm(EMPTY_RECORD);
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setErrorMessage("");
    setNotice("");

    const customFields = {};
    for (const field of customFieldRows) {
      const name = field.name.trim();
      const normalizedName = name.toLowerCase();
      if (Object.keys(customFields).some(
        (existingName) => existingName.toLowerCase() === normalizedName,
      )) {
        setErrorMessage("Custom field names must be unique.");
        return;
      }
      customFields[name] = field.value.trim();
    }

    setIsSubmitting(true);
    try {
      const request = { ...form, customFields };
      const saved = editingIpid
        ? await updateDischarge(editingIpid, request)
        : await createDischarge(request);
      setRecords((items) =>
        editingIpid
          ? items.map((item) => (item.ipid === saved.ipid ? saved : item))
          : [saved, ...items],
      );
      setNotice(editingIpid ? "Demo record updated." : "Demo record added.");
      cancelEditing();
    } catch (error) {
      setErrorMessage(error.message);
    } finally {
      setIsSubmitting(false);
    }
  }

  function updateField(event) {
    const { name, value } = event.target;
    setForm((current) => ({ ...current, [name]: value }));
  }

  function updateCustomField(index, name, value) {
    setForm((current) => ({
      ...current,
      customFields: (Array.isArray(current.customFields)
        ? current.customFields
        : []
      ).map((field, fieldIndex) =>
        fieldIndex === index ? { ...field, [name]: value } : field,
      ),
    }));
  }

  return (
    <section className="platform-card discharge-panel" aria-labelledby="discharge-title">
      <h3 id="discharge-title">Discharge API demo records</h3>
      <p className="form-description">
        These records are returned by the public read-only API. Use synthetic
        data only; never enter real patient information here.
      </p>
      <p className="discharge-api-path">
        GET /v1/discharges?limit=25&amp;offset=0
        <br />
        GET /v1/discharges/{`{IPID}`}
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

      <form className="platform-form discharge-form" onSubmit={handleSubmit}>
        <label htmlFor="discharge-ipid">IPID</label>
        <input
          id="discharge-ipid"
          name="ipid"
          maxLength={40}
          pattern={IPID_PATTERN}
          required
          disabled={Boolean(editingIpid)}
          value={form.ipid}
          onChange={updateField}
        />
        <label htmlFor="discharge-patient-name">Demo patient name</label>
        <input
          id="discharge-patient-name"
          name="patientName"
          maxLength={120}
          required
          value={form.patientName}
          onChange={updateField}
        />
        <label htmlFor="discharge-admission-date">Admission date</label>
        <input
          id="discharge-admission-date"
          name="admissionDate"
          type="date"
          required
          value={form.admissionDate}
          onChange={updateField}
        />
        <label htmlFor="discharge-discharge-date">Discharge date</label>
        <input
          id="discharge-discharge-date"
          name="dischargeDate"
          type="date"
          required
          value={form.dischargeDate}
          onChange={updateField}
        />
        <label htmlFor="discharge-diagnosis">Demo diagnosis</label>
        <input
          id="discharge-diagnosis"
          name="diagnosis"
          maxLength={300}
          required
          value={form.diagnosis}
          onChange={updateField}
        />
        <label htmlFor="discharge-summary">Discharge summary</label>
        <textarea
          id="discharge-summary"
          name="dischargeSummary"
          maxLength={2000}
          required
          rows={3}
          value={form.dischargeSummary}
          onChange={updateField}
        />
        <label htmlFor="discharge-medications">Demo medications</label>
        <textarea
          id="discharge-medications"
          name="medications"
          maxLength={1000}
          required
          rows={2}
          value={form.medications}
          onChange={updateField}
        />
        <label htmlFor="discharge-follow-up">Follow-up instructions</label>
        <textarea
          id="discharge-follow-up"
          name="followUpInstructions"
          maxLength={2000}
          required
          rows={2}
          value={form.followUpInstructions}
          onChange={updateField}
        />
        <div className="discharge-custom-fields">
          <div className="discharge-custom-fields-header">
            <h4>Additional fields (optional)</h4>
            <button
              className="secondary-button"
              type="button"
              disabled={customFieldRows.length >= 25}
              onClick={() =>
                setForm((current) => ({
                  ...current,
                  customFields: [
                    ...(Array.isArray(current.customFields)
                      ? current.customFields
                      : []),
                    { name: "", value: "" },
                  ],
                }))
              }
            >
              Add field
            </button>
          </div>
          {customFieldRows.map((field, index) => (
            <div className="discharge-custom-field-row" key={index}>
              <label htmlFor={`custom-field-name-${index}`}>Field name</label>
              <input
                id={`custom-field-name-${index}`}
                maxLength={40}
                pattern={CUSTOM_FIELD_NAME_PATTERN}
                placeholder="Contact number"
                required
                value={field.name}
                onChange={(event) =>
                  updateCustomField(index, "name", event.target.value)
                }
              />
              <label htmlFor={`custom-field-value-${index}`}>Value</label>
              <input
                id={`custom-field-value-${index}`}
                maxLength={2000}
                placeholder="Enter a demo value"
                required
                value={field.value}
                onChange={(event) =>
                  updateCustomField(index, "value", event.target.value)
                }
              />
              <button
                className="secondary-button"
                type="button"
                aria-label={`Remove custom field ${field.name || index + 1}`}
                onClick={() =>
                  setForm((current) => ({
                    ...current,
                    customFields: (Array.isArray(current.customFields)
                      ? current.customFields
                      : []
                    ).filter(
                      (_, fieldIndex) => fieldIndex !== index,
                    ),
                  }))
                }
              >
                Remove
              </button>
            </div>
          ))}
        </div>
        <div className="discharge-form-actions">
          <button
            className="primary-button"
            type="submit"
            disabled={isSubmitting}
          >
            {editingIpid ? "Save changes" : "Add demo record"}
          </button>
          {editingIpid && (
            <button
              className="secondary-button"
              type="button"
              onClick={cancelEditing}
            >
              Cancel
            </button>
          )}
        </div>
      </form>

      <h4 className="discharge-records-heading">Saved records</h4>
      {isLoading ? (
        <p className="platform-empty" role="status">Loading demo records...</p>
      ) : records.length === 0 ? (
        <p className="platform-empty">No demo discharge records saved.</p>
      ) : (
        <ul className="platform-list discharge-record-list">
          {records.map((record) => (
            <li className="resource-list-item" key={record.ipid}>
              <span>
                <strong>{record.ipid} · {record.patientName}</strong>
                <br />
                {record.admissionDate} to {record.dischargeDate}
                <br />
                {record.diagnosis}
                {Object.entries(record.customFields || {}).map(([name, value]) => (
                  <Fragment key={name}>
                    <br />
                    <strong>{name}:</strong> {value}
                  </Fragment>
                ))}
              </span>
              <button
                className="secondary-button"
                type="button"
                onClick={() => startEditing(record)}
              >
                Edit
              </button>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}

export default DischargeRecordsPanel;
