package com.hospitalmanagement.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hospitalmanagement.discharge.repository.DischargeRecordSchemaMigration;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:sqlite:file:discharge-api-test?mode=memory&cache=shared",
        "spring.datasource.hikari.maximum-pool-size=1",
        "spring.datasource.hikari.minimum-idle=1"
})
class DischargeControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private DischargeRecordSchemaMigration dischargeRecordSchemaMigration;

    @Test
    void publicApiListsAndRetrievesSyntheticDischargesWithoutSigningIn() throws Exception {
        mockMvc.perform(get("/v1/discharges?limit=1&offset=0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].ipid").value("DEMO-IPID-002"))
                .andExpect(jsonPath("$[0].patientName").value("Demo Patient Two"));

        mockMvc.perform(get("/v1/discharges/DEMO-IPID-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ipid").value("DEMO-IPID-001"))
                .andExpect(jsonPath("$.diagnosis").value(
                        "Demo diagnosis: mild dehydration"
                ));
    }

    @Test
    void publicApiValidatesPaginationAndReportsUnknownIpids() throws Exception {
        mockMvc.perform(get("/v1/discharges?limit=101"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/v1/discharges?offset=-1"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/v1/discharges/UNKNOWN-IPID"))
                .andExpect(status().isNotFound());
    }

    @Test
    void editingDischargesRequiresPlatformAdminAndPersistsChanges() throws Exception {
        mockMvc.perform(get("/api/platform/discharges"))
                .andExpect(status().isUnauthorized());

        var superAdmin = user("platform_admin").roles("SUPER_ADMIN");
        Map<String, Object> update = record(
                "DEMO-IPID-001",
                "Updated Demo Patient"
        );
        update.put("customFields", Map.of(
                "contactNumber",
                "+1-202-555-0142",
                "demoWard",
                "North"
        ));
        mockMvc.perform(put("/api/platform/discharges/DEMO-IPID-001")
                        .with(superAdmin)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(update)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.patientName").value("Updated Demo Patient"))
                .andExpect(jsonPath("$.customFields.contactNumber")
                        .value("+1-202-555-0142"))
                .andExpect(jsonPath("$.customFields.demoWard").value("North"));

        mockMvc.perform(get("/v1/discharges/DEMO-IPID-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.patientName").value("Updated Demo Patient"))
                .andExpect(jsonPath("$.customFields.contactNumber")
                        .value("+1-202-555-0142"));
    }

    @Test
    void platformAdminCanAddARecordAndRejectsDuplicateIpids() throws Exception {
        var superAdmin = user("platform_admin").roles("SUPER_ADMIN");
        String request = json(record("DEMO-IPID-003", "Demo Patient Three"));

        mockMvc.perform(post("/api/platform/discharges")
                        .with(superAdmin)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ipid").value("DEMO-IPID-003"))
                .andExpect(jsonPath("$.customFields").isEmpty());

        mockMvc.perform(post("/api/platform/discharges")
                        .with(superAdmin)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isConflict());
    }

    @Test
    void migrationAddsCustomFieldsToAnExistingDatabase() throws Exception {
        jdbcTemplate.execute(
                "ALTER TABLE demo_discharge_records DROP COLUMN custom_fields"
        );

        dischargeRecordSchemaMigration.migrate();

        mockMvc.perform(get("/v1/discharges/DEMO-IPID-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customFields").isEmpty());
    }

    private Map<String, Object> record(String ipid, String patientName) {
        return new HashMap<>(Map.of(
                "ipid", ipid,
                "patientName", patientName,
                "admissionDate", "2025-11-12",
                "dischargeDate", "2025-11-14",
                "diagnosis", "Demo diagnosis",
                "dischargeSummary", "Synthetic demonstration record.",
                "medications", "Demo only: no real prescription.",
                "followUpInstructions", "Demo only: fictional follow-up."
        ));
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }
}
