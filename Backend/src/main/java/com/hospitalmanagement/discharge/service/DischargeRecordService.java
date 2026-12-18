package com.hospitalmanagement.discharge.service;

import com.hospitalmanagement.discharge.dto.DischargeRecordRequest;
import com.hospitalmanagement.discharge.dto.DischargeRecordResponse;
import com.hospitalmanagement.discharge.model.DischargeRecord;
import com.hospitalmanagement.discharge.repository.DischargeRecordRepository;
import com.hospitalmanagement.exception.InvalidInputException;
import com.hospitalmanagement.exception.ResourceConflictException;
import com.hospitalmanagement.exception.ResourceNotFoundException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DischargeRecordService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final int MAX_CUSTOM_FIELD_COUNT = 25;
    private static final int MAX_CUSTOM_FIELD_VALUE_LENGTH = 2000;
    private static final Pattern CUSTOM_FIELD_NAME_PATTERN =
            Pattern.compile("[A-Za-z][A-Za-z0-9 _-]{0,39}");

    private final DischargeRecordRepository dischargeRecordRepository;

    public DischargeRecordService(DischargeRecordRepository dischargeRecordRepository) {
        this.dischargeRecordRepository = dischargeRecordRepository;
    }

    @Transactional(readOnly = true)
    public List<DischargeRecordResponse> list(int limit, int offset) {
        if (limit < 1 || limit > MAX_PAGE_SIZE) {
            throw new InvalidInputException("The limit must be between 1 and 100.");
        }
        if (offset < 0) {
            throw new InvalidInputException("The offset must be zero or greater.");
        }
        return dischargeRecordRepository.findAll(limit, offset).stream()
                .map(DischargeRecordService::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public DischargeRecordResponse get(String ipid) {
        return dischargeRecordRepository.findByIpid(ipid)
                .map(DischargeRecordService::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No discharge record was found for that IPID."
                ));
    }

    @Transactional
    public DischargeRecordResponse create(DischargeRecordRequest request) {
        DischargeRecord record = toRecord(request);
        validateDates(record);
        return dischargeRecordRepository.insert(record)
                .map(DischargeRecordService::toResponse)
                .orElseThrow(() -> new ResourceConflictException(
                        "A discharge record with that IPID already exists."
                ));
    }

    @Transactional
    public DischargeRecordResponse update(String ipid, DischargeRecordRequest request) {
        if (!ipid.equalsIgnoreCase(request.ipid())) {
            throw new InvalidInputException("The IPID in the URL must match the request body.");
        }
        DischargeRecord record = toRecord(request);
        validateDates(record);
        return dischargeRecordRepository.update(ipid, record)
                .map(DischargeRecordService::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No discharge record was found for that IPID."
                ));
    }

    private static void validateDates(DischargeRecord record) {
        if (record.dischargeDate().isBefore(record.admissionDate())) {
            throw new InvalidInputException(
                    "The discharge date cannot be before the admission date."
            );
        }
    }

    private static DischargeRecord toRecord(DischargeRecordRequest request) {
        return new DischargeRecord(
                request.ipid().trim(),
                request.patientName().trim(),
                request.admissionDate(),
                request.dischargeDate(),
                request.diagnosis().trim(),
                request.dischargeSummary().trim(),
                request.medications().trim(),
                request.followUpInstructions().trim(),
                normalizeCustomFields(request.customFields()),
                null
        );
    }

    private static Map<String, String> normalizeCustomFields(
            Map<String, String> customFields
    ) {
        if (customFields == null || customFields.isEmpty()) {
            return Map.of();
        }
        if (customFields.size() > MAX_CUSTOM_FIELD_COUNT) {
            throw new InvalidInputException("A record can have at most 25 custom fields.");
        }

        Map<String, String> normalized = new LinkedHashMap<>();
        Set<String> normalizedNames = new java.util.HashSet<>();
        for (var entry : customFields.entrySet()) {
            String name = entry.getKey() == null ? "" : entry.getKey().trim();
            String value = entry.getValue() == null ? "" : entry.getValue().trim();
            if (!CUSTOM_FIELD_NAME_PATTERN.matcher(name).matches()) {
                throw new InvalidInputException(
                        "Custom field names must start with a letter and contain only "
                                + "letters, numbers, spaces, underscores, or hyphens "
                                + "(up to 40 characters)."
                );
            }
            if (value.isBlank() || value.length() > MAX_CUSTOM_FIELD_VALUE_LENGTH) {
                throw new InvalidInputException(
                        "Custom field values must contain 1-2000 characters."
                );
            }
            if (!normalizedNames.add(name.toLowerCase(Locale.ROOT))) {
                throw new InvalidInputException(
                        "Custom field names must be unique, ignoring letter case."
                );
            }
            normalized.put(name, value);
        }
        return Map.copyOf(normalized);
    }

    private static DischargeRecordResponse toResponse(DischargeRecord record) {
        return new DischargeRecordResponse(
                record.ipid(),
                record.patientName(),
                record.admissionDate(),
                record.dischargeDate(),
                record.diagnosis(),
                record.dischargeSummary(),
                record.medications(),
                record.followUpInstructions(),
                record.customFields(),
                record.updatedAt()
        );
    }
}
