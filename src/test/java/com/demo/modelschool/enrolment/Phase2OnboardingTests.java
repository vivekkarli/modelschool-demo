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

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:phase2-tests;DB_CLOSE_DELAY=-1")
@Transactional
class Phase2OnboardingTests {

    @Autowired
    private MockMvc mockMvc;

    private Integer enrolQuick(String firstName, int standardId, String section) throws Exception {
        String body = """
                {
                  "student": { "firstName": "%s" },
                  "enrolment": { "academicYear": "2026-27", "standardId": %d, "section": "%s" }
                }
                """.formatted(firstName, standardId, section);
        MvcResult result = mockMvc.perform(post("/api/v1/enrolments").with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.studentId");
    }

    @Test
    void guardianAddUpdateReuseAndUnlinkFlow() throws Exception {
        Integer student1 = enrolQuick("Aarav", 3, "A");
        Integer student2 = enrolQuick("Diya", 1, "B");

        String newGuardianBody = """
                {
                  "relationshipName": "father",
                  "newGuardian": {
                    "name": "Mahesh Joshi",
                    "phoneNumber": "9845098765",
                    "addressLine1": "77 Lake View",
                    "district": "Bengaluru Urban",
                    "state": "Karnataka",
                    "pinCode": "560002"
                  }
                }
                """;
        MvcResult created = mockMvc.perform(post("/api/v1/students/{id}/guardians", student1).with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(newGuardianBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.relationshipName").value("FATHER"))
                .andReturn();
        Integer guardianId = JsonPath.read(created.getResponse().getContentAsString(), "$.guardianId");

        // Duplicate newGuardian rejected with 409
        mockMvc.perform(post("/api/v1/students/{id}/guardians", student2).with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(newGuardianBody))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("GUARDIAN_ALREADY_EXISTS"));

        // Link existing guardian to sibling
        mockMvc.perform(post("/api/v1/students/{id}/guardians", student2).with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "guardianId": %d, "relationshipName": "FATHER" }
                                """.formatted(guardianId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.guardianId").value(guardianId));

        // Update relationship
        mockMvc.perform(patch("/api/v1/students/{id}/guardians/{gid}", student2, guardianId).with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "relationshipName": "GUARDIAN" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.relationshipName").value("GUARDIAN"));

        // Student 1 readiness now shows hasGuardian = true
        mockMvc.perform(get("/api/v1/students/{id}/enrolments/2026-27", student1).with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.readiness.hasGuardian").value(true))
                .andExpect(jsonPath("$.readiness.pendingSteps", hasSize(0)));

        // Unlink guardian
        mockMvc.perform(delete("/api/v1/students/{id}/guardians/{gid}", student2, guardianId).with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN"))))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/v1/students/{id}/guardians/{gid}", student2, guardianId).with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("GUARDIAN_LINK_NOT_FOUND"));
    }

    @Test
    void addAndRemoveActivitiesWithFeeRecalculation() throws Exception {
        Integer studentId = enrolQuick("Karan", 3, "A"); // Grade 10 = 32000

        // Add Sports (id=1, 4000) & Yoga (id=2, 2500) with recalculateFee=true -> 38500
        mockMvc.perform(post("/api/v1/students/{id}/enrolments/2026-27/activities", studentId).with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "activityIds": [1, 2], "recalculateFee": true }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activities", hasSize(2)))
                .andExpect(jsonPath("$.feeDetails.totalFees").value(38500.00));

        // Adding same activity again -> 409
        mockMvc.perform(post("/api/v1/students/{id}/enrolments/2026-27/activities", studentId).with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "activityIds": [1] }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ACTIVITY_ALREADY_ENROLLED"));

        // Adding 2025-26 activity (id=5) to 2026-27 enrolment -> 422
        mockMvc.perform(post("/api/v1/students/{id}/enrolments/2026-27/activities", studentId).with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "activityIds": [5] }
                                """))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("ACTIVITY_YEAR_MISMATCH"));

        // Remove Yoga (id=2) with recalculateFee=true -> 36000
        mockMvc.perform(delete("/api/v1/students/{id}/enrolments/2026-27/activities/2", studentId).with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .param("recalculateFee", "true"))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/students/{id}/enrolments/2026-27", studentId).with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activities", hasSize(1)))
                .andExpect(jsonPath("$.feeDetails.totalFees").value(36000.00));
    }

    @Test
    void addAndRevokeScholarshipsWithFeeRecalculationAndPaidGuard() throws Exception {
        String body = """
                {
                  "student": { "firstName": "Pooja" },
                  "enrolment": { "academicYear": "2026-27", "standardId": 3, "section": "B" },
                  "fee": { "initialPayment": 30000.00 }
                }
                """;
        MvcResult result = mockMvc.perform(post("/api/v1/enrolments").with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        Integer studentId = JsonPath.read(result.getResponse().getContentAsString(), "$.studentId");

        // Merit Scholarship (id=1, 5000): 32000 - 5000 = 27000 < 30000 already paid -> 422
        mockMvc.perform(post("/api/v1/students/{id}/enrolments/2026-27/scholarships", studentId).with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "scholarshipIds": [1], "recalculateFee": true }
                                """))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("FEE_BELOW_PAID_AMOUNT"));

        // Award Sports Scholarship (id=2, 3000) without recalc -> succeeds, keeps 32000
        mockMvc.perform(post("/api/v1/students/{id}/enrolments/2026-27/scholarships", studentId).with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "scholarshipIds": [2], "recalculateFee": false }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scholarships", hasSize(1)))
                .andExpect(jsonPath("$.feeDetails.totalFees").value(32000.00));

        // Revoke Sports Scholarship (id=2) with recalc -> 32000
        mockMvc.perform(delete("/api/v1/students/{id}/enrolments/2026-27/scholarships/2", studentId).with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .param("recalculateFee", "true"))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/students/{id}/enrolments/2026-27", studentId).with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scholarships", hasSize(0)))
                .andExpect(jsonPath("$.feeDetails.totalFees").value(32000.00));
    }

    @Test
    void phase2EndpointsExistAndHideValidationHelperInSwagger() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.components.schemas.AddGuardianRequest.properties.guardianReferenceValid").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/v1/students/{studentId}/guardians'].post").exists())
                .andExpect(jsonPath("$.paths['/api/v1/students/{studentId}/guardians/{guardianId}'].patch").exists())
                .andExpect(jsonPath("$.paths['/api/v1/students/{studentId}/guardians/{guardianId}'].delete").exists())
                .andExpect(jsonPath("$.paths['/api/v1/students/{studentId}/enrolments/{academicYear}/activities'].post").exists())
                .andExpect(jsonPath("$.paths['/api/v1/students/{studentId}/enrolments/{academicYear}/activities/{activityId}'].delete").exists())
                .andExpect(jsonPath("$.paths['/api/v1/students/{studentId}/enrolments/{academicYear}/scholarships'].post").exists())
                .andExpect(jsonPath("$.paths['/api/v1/students/{studentId}/enrolments/{academicYear}/scholarships/{scholarshipId}'].delete").exists());
    }
}
