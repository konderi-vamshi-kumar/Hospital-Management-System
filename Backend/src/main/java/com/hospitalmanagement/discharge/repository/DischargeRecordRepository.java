package com.hospitalmanagement.discharge.repository;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hospitalmanagement.discharge.model.DischargeRecord;
import com.hospitalmanagement.util.UtcTimestamp;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class DischargeRecordRepository {

    private static final String COLUMNS = """
            ipid, patient_name, admission_date, discharge_date, diagnosis,
            discharge_summary, medications, follow_up_instructions, custom_fields,
            updated_at
            """;

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;
    private final RowMapper<DischargeRecord> rowMapper;

    public DischargeRecordRepository(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
        this.rowMapper = (resultSet, rowNumber) -> new DischargeRecord(
                resultSet.getString("ipid"),
                resultSet.getString("patient_name"),
                java.time.LocalDate.parse(resultSet.getString("admission_date")),
                java.time.LocalDate.parse(resultSet.getString("discharge_date")),
                resultSet.getString("diagnosis"),
                resultSet.getString("discharge_summary"),
                resultSet.getString("medications"),
                resultSet.getString("follow_up_instructions"),
                readCustomFields(resultSet.getString("custom_fields")),
                resultSet.getString("updated_at")
        );
    }

    public List<DischargeRecord> findAll(int limit, int offset) {
        return jdbcTemplate.query(
                """
                SELECT %s
                FROM demo_discharge_records
                ORDER BY discharge_date DESC, lower(ipid)
                LIMIT ? OFFSET ?
                """.formatted(COLUMNS),
                rowMapper,
                limit,
                offset
        );
    }

    public Optional<DischargeRecord> findByIpid(String ipid) {
        return jdbcTemplate.query(
                "SELECT " + COLUMNS
                        + " FROM demo_discharge_records WHERE lower(ipid) = lower(?)",
                rowMapper,
                ipid
        ).stream().findFirst();
    }

    public Optional<DischargeRecord> insert(DischargeRecord record) {
        return jdbcTemplate.query(
                """
                INSERT INTO demo_discharge_records (
                    ipid, patient_name, admission_date, discharge_date, diagnosis,
                    discharge_summary, medications, follow_up_instructions,
                    custom_fields
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT DO NOTHING
                RETURNING %s
                """.formatted(COLUMNS),
                rowMapper,
                record.ipid(),
                record.patientName(),
                record.admissionDate().toString(),
                record.dischargeDate().toString(),
                record.diagnosis(),
                record.dischargeSummary(),
                record.medications(),
                record.followUpInstructions(),
                writeCustomFields(record.customFields())
        ).stream().findFirst();
    }

    public Optional<DischargeRecord> update(String ipid, DischargeRecord record) {
        return jdbcTemplate.query(
                """
                UPDATE demo_discharge_records
                SET patient_name = ?, admission_date = ?, discharge_date = ?,
                    diagnosis = ?, discharge_summary = ?, medications = ?,
                    follow_up_instructions = ?, custom_fields = ?,
                    updated_at = ?
                WHERE lower(ipid) = lower(?)
                RETURNING %s
                """.formatted(COLUMNS),
                rowMapper,
                record.patientName(),
                record.admissionDate().toString(),
                record.dischargeDate().toString(),
                record.diagnosis(),
                record.dischargeSummary(),
                record.medications(),
                record.followUpInstructions(),
                writeCustomFields(record.customFields()),
                UtcTimestamp.now(),
                ipid
        ).stream().findFirst();
    }

    private Map<String, String> readCustomFields(String customFieldsJson) {
        try {
            return objectMapper.readValue(
                    customFieldsJson,
                    new TypeReference<Map<String, String>>() {
                    }
            );
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException(
                    "Stored discharge custom fields are not valid JSON.",
                    exception
            );
        }
    }

    private String writeCustomFields(Map<String, String> customFields) {
        try {
            return objectMapper.writeValueAsString(customFields);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException(
                    "Discharge custom fields could not be serialized.",
                    exception
            );
        }
    }
}
