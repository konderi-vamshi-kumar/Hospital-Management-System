package com.hospitalmanagement.discharge.model;

import java.time.LocalDate;
import java.util.Map;

public record DischargeRecord(
        String ipid,
        String patientName,
        LocalDate admissionDate,
        LocalDate dischargeDate,
        String diagnosis,
        String dischargeSummary,
        String medications,
        String followUpInstructions,
        Map<String, String> customFields,
        String updatedAt
) {
}
