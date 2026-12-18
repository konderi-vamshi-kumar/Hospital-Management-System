package com.hospitalmanagement.discharge.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.Map;

public record DischargeRecordRequest(
        @NotBlank
        @Pattern(regexp = "[A-Za-z0-9][A-Za-z0-9._-]{0,39}")
        String ipid,
        @NotBlank @Size(max = 120) String patientName,
        @NotNull LocalDate admissionDate,
        @NotNull LocalDate dischargeDate,
        @NotBlank @Size(max = 300) String diagnosis,
        @NotBlank @Size(max = 2000) String dischargeSummary,
        @NotBlank @Size(max = 1000) String medications,
        @NotBlank @Size(max = 2000) String followUpInstructions,
        @Size(max = 25) Map<String, String> customFields
) {
}
