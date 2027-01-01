package com.demo.modelschool.enrolment;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:reenrol-tests;DB_CLOSE_DELAY=-1")
@Transactional
class ReEnrolTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void promoteStudentAcrossAcademicYearsWithSharedGuardianAndIndependentFees() throws Exception {
        String admit2025 = """
                {
                  "student": { "firstName": "Aarav", "lastName": "Sharma" },
                  "enrolment": { "academicYear": "2025-26", "standardId": 1, "section": "A" },
                  "guardians": [
                    {
                      "relationshipName": "FATHER",
                      "newGuardian": {
                        "name": "Ramesh Sharma",
                        "phoneNumber": "9845011111",
                        "addressLine1": "12 MG Road",
                        "district": "Bengaluru Urban",
                        "state": "Karnataka",
                        "pinCode": "560001"
                      }
                    }
                  ],
                  "fee": { "initialPayment": 23000.00 }
                }
                """;
        MvcResult r1 = mockMvc.perform(post("/api/v1/enrolments").with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(admit2025))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.feeDetails.totalFees").value(23000.00))
                .andExpect(jsonPath("$.readiness.feeStatus").value("CLEARED"))
                .andReturn();
        Integer studentId = JsonPath.read(r1.getResponse().getContentAsString(), "$.studentId");

        // Promote to Grade 9 section B for 2026-27 (28000) + Sports (4000) - Merit (5000) = 27000
        String promote2026 = """
                {
                  "academicYear": "2026-27",
                  "standardId": 2,
                  "section": "B",
                  "activityIds": [1],
                  "scholarshipIds": [1],
                  "fee": {
                    "initialPayment": 10000.00,
                    "nextInstalmentOn": "2027-01-15",
                    "remarks": "Promoted to Grade 9"
                  }
                }
                """;
        mockMvc.perform(post("/api/v1/students/{id}/enrolments", studentId).with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(promote2026))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/students/" + studentId + "/enrolments/2026-27"))
                .andExpect(jsonPath("$.guardians", hasSize(1)))
                .andExpect(jsonPath("$.feeDetails.totalFees").value(27000.00))
                .andExpect(jsonPath("$.feeDetails.totalPaid").value(10000.00))
                .andExpect(jsonPath("$.feeDetails.dueAmount").value(17000.00))
                .andExpect(jsonPath("$.readiness.hasGuardian").value(true))
                .andExpect(jsonPath("$.readiness.feeStatus").value("PARTIALLY_PAID"));

        // History returns both years newest-first
        mockMvc.perform(get("/api/v1/students/{id}/enrolments", studentId).with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.guardians", hasSize(1)))
                .andExpect(jsonPath("$.enrolments", hasSize(2)))
                .andExpect(jsonPath("$.enrolments[0].academicYear").value("2026-27"))
                .andExpect(jsonPath("$.enrolments[0].feeDetails.dueAmount").value(17000.00))
                .andExpect(jsonPath("$.enrolments[1].academicYear").value("2025-26"))
                .andExpect(jsonPath("$.enrolments[1].feeDetails.isCleared").value(true));
    }

    @Test
    void reEnrolSupportsManualFeeOverrideAndRejectsDuplicatesAndMismatchedYear() throws Exception {
        String admit = """
                {
                  "student": { "firstName": "Vivaan" },
                  "enrolment": { "academicYear": "2025-26", "standardId": 1, "section": "A" }
                }
                """;
        MvcResult r1 = mockMvc.perform(post("/api/v1/enrolments").with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(admit))
                .andExpect(status().isCreated())
                .andReturn();
        Integer studentId = JsonPath.read(r1.getResponse().getContentAsString(), "$.studentId");

        // Duplicate enrolment in same year -> 409
        mockMvc.perform(post("/api/v1/students/{id}/enrolments", studentId).with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "academicYear": "2025-26", "standardId": 2, "section": "A" }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ENROLMENT_ALREADY_EXISTS"));

        // 2025-26 activity (id=5) on 2026-27 re-enrolment -> 422
        mockMvc.perform(post("/api/v1/students/{id}/enrolments", studentId).with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "academicYear": "2026-27", "standardId": 2, "section": "A", "activityIds": [5] }
                                """))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("ACTIVITY_YEAR_MISMATCH"));

        // Valid manual override paid in full
        mockMvc.perform(post("/api/v1/students/{id}/enrolments", studentId).with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "academicYear": "2026-27",
                                  "standardId": 2,
                                  "section": "A",
                                  "fee": {
                                    "totalFees": 22000.00,
                                    "initialPayment": 22000.00,
                                    "nextInstalmentOn": "2027-01-15",
                                    "remarks": "Principal waiver"
                                  }
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.feeDetails.totalFees").value(22000.00))
                .andExpect(jsonPath("$.feeDetails.manualFeeOverride").value(true))
                .andExpect(jsonPath("$.feeDetails.nextInstalmentOn").value(nullValue()))
                .andExpect(jsonPath("$.feeDetails.remarks", containsString("Manual fee override")))
                .andExpect(jsonPath("$.readiness.feeStatus").value("CLEARED"));

        // Unknown student -> 404
        mockMvc.perform(post("/api/v1/students/999999/enrolments").with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "academicYear": "2026-27", "standardId": 2, "section": "A" }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("STUDENT_NOT_FOUND"));
    }

    @Test
    void reEnrolEndpointIsDocumentedInSwagger() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/students/{studentId}/enrolments'].post").exists());
    }
}
