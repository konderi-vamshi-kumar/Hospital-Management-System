package com.hospitalmanagement.discharge.dto;

import java.time.LocalDate;
import java.util.Map;

public record DischargeRecordResponse(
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
