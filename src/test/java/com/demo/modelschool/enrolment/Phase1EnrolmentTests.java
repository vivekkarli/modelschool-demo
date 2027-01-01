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
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:phase1-tests;DB_CLOSE_DELAY=-1")
@Transactional
class Phase1EnrolmentTests {

    @Autowired
    private MockMvc mockMvc;

    private Integer enrolQuick(String firstName, int standardId, String section) throws Exception {
        return enrolQuick(firstName, null, null, standardId, section);
    }

    private Integer enrolQuick(String firstName, String email, String phoneNumber, int standardId, String section) throws Exception {
        String contactJson = "";
        if (email != null) {
            contactJson += ", \"email\": \"%s\"".formatted(email);
        }
        if (phoneNumber != null) {
            contactJson += ", \"phoneNumber\": \"%s\"".formatted(phoneNumber);
        }
        String body = """
                {
                  "student": { "firstName": "%s"%s },
                  "enrolment": { "academicYear": "2026-27", "standardId": %d, "section": "%s" }
                }
                """.formatted(firstName, contactJson, standardId, section);

        MvcResult result = mockMvc.perform(post("/api/v1/enrolments").with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.studentId");
    }

    @Test
    void swaggerHidesGuardianReferenceValidHelper() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.components.schemas.GuardianAssignmentRequest.properties.guardianReferenceValid").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/v1/enrolments'].get").exists())
                .andExpect(jsonPath("$.paths['/api/v1/students/{studentId}/enrolments'].get").exists())
                .andExpect(jsonPath("$.paths['/api/v1/students/{studentId}/enrolments/{academicYear}'].get").exists())
                .andExpect(jsonPath("$.paths['/api/v1/students/{studentId}/enrolments/{academicYear}'].put").exists())
                .andExpect(jsonPath("$.paths['/api/v1/students/{studentId}'].get").exists())
                .andExpect(jsonPath("$.paths['/api/v1/students/{studentId}'].patch").exists());
    }

    @Test
    void getStudentEnrolmentHistoryAndSingleEnrolment() throws Exception {
        Integer studentId = enrolQuick("Ananya", "ananya@modelschool.edu", "9845000111", 3, "A");

        mockMvc.perform(get("/api/v1/students/{id}/enrolments", studentId).with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentId").value(studentId))
                .andExpect(jsonPath("$.firstName").value("Ananya"))
                .andExpect(jsonPath("$.email").value("ananya@modelschool.edu"))
                .andExpect(jsonPath("$.phoneNumber").value("9845000111"))
                .andExpect(jsonPath("$.enrolments", hasSize(1)))
                .andExpect(jsonPath("$.enrolments[0].academicYear").value("2026-27"))
                .andExpect(jsonPath("$.enrolments[0].studentClass.standardName").value("Grade 10"))
                .andExpect(jsonPath("$.enrolments[0].feeDetails.totalFees").value(32000.00))
                .andExpect(jsonPath("$.enrolments[0].readiness.pendingSteps", hasItem("GUARDIAN_DETAILS")));

        mockMvc.perform(get("/api/v1/students/{id}/enrolments/2026-27", studentId).with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentId").value(studentId))
                .andExpect(jsonPath("$.email").value("ananya@modelschool.edu"))
                .andExpect(jsonPath("$.phoneNumber").value("9845000111"))
                .andExpect(jsonPath("$.studentClass.section").value("A"))
                .andExpect(jsonPath("$.feeDetails.dueAmount").value(32000.00));

        mockMvc.perform(get("/api/v1/students/{id}/enrolments/2025-26", studentId).with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ENROLMENT_NOT_FOUND"));
    }

    @Test
    void searchEnrolmentsSupportsIncompleteOnlyFilter() throws Exception {
        enrolQuick("NoGuardianStudent", "noguardian@modelschool.edu", "9845000222", 1, "A");

        String fullBody = """
                {
                  "student": { "firstName": "CompleteStudent" },
                  "enrolment": { "academicYear": "2026-27", "standardId": 1, "section": "A" },
                  "guardians": [
                    {
                      "relationshipName": "MOTHER",
                      "newGuardian": {
                        "name": "Lata Nair",
                        "phoneNumber": "9845000999",
                        "addressLine1": "10 Main St",
                        "district": "Chennai",
                        "state": "Tamil Nadu",
                        "pinCode": "600001"
                      }
                    }
                  ]
                }
                """;
        mockMvc.perform(post("/api/v1/enrolments").with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(fullBody))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/enrolments").with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .param("academicYear", "2026-27")
                        .param("standardId", "1")
                        .param("section", "A"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));

        mockMvc.perform(get("/api/v1/enrolments").with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .param("academicYear", "2026-27")
                        .param("incompleteOnly", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].firstName").value("NoGuardianStudent"))
                .andExpect(jsonPath("$.content[0].email").value("noguardian@modelschool.edu"))
                .andExpect(jsonPath("$.content[0].phoneNumber").value("9845000222"))
                .andExpect(jsonPath("$.content[0].hasGuardian").value(false))
                .andExpect(jsonPath("$.content[0].pendingSteps", hasItem("GUARDIAN_DETAILS")));
    }

    @Test
    void transferRecalculatesFeeWhenRequested() throws Exception {
        Integer studentId = enrolQuick("Ishita", 1, "A"); // Grade 8 = 25000

        String transferBody = """
                {
                  "standardId": 3,
                  "section": "B",
                  "recalculateFee": true,
                  "remarks": "Promoted to Grade 10 B"
                }
                """;

        mockMvc.perform(put("/api/v1/students/{id}/enrolments/2026-27", studentId).with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transferBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentClass.standardName").value("Grade 10"))
                .andExpect(jsonPath("$.studentClass.section").value("B"))
                .andExpect(jsonPath("$.feeDetails.totalFees").value(32000.00))
                .andExpect(jsonPath("$.feeDetails.remarks", containsString("Promoted to Grade 10 B")));
    }

    @Test
    void transferWithoutRecalculatePreservesManualFeeOverride() throws Exception {
        String body = """
                {
                  "student": { "firstName": "Reyansh" },
                  "enrolment": { "academicYear": "2026-27", "standardId": 1, "section": "A" },
                  "fee": { "totalFees": 20000.00 }
                }
                """;
        MvcResult result = mockMvc.perform(post("/api/v1/enrolments").with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        Integer studentId = JsonPath.read(result.getResponse().getContentAsString(), "$.studentId");

        String transferBody = """
                {
                  "standardId": 3,
                  "section": "A",
                  "recalculateFee": false
                }
                """;

        mockMvc.perform(put("/api/v1/students/{id}/enrolments/2026-27", studentId).with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transferBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentClass.standardName").value("Grade 10"))
                .andExpect(jsonPath("$.feeDetails.totalFees").value(20000.00))
                .andExpect(jsonPath("$.feeDetails.manualFeeOverride").value(true));
    }

    @Test
    void transferRejectsRecalculationBelowAlreadyPaidAmount() throws Exception {
        String body = """
                {
                  "student": { "firstName": "Sanya" },
                  "enrolment": { "academicYear": "2026-27", "standardId": 3, "section": "A" },
                  "fee": { "initialPayment": 30000.00 }
                }
                """;
        MvcResult result = mockMvc.perform(post("/api/v1/enrolments").with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        Integer studentId = JsonPath.read(result.getResponse().getContentAsString(), "$.studentId");

        String transferBody = """
                {
                  "standardId": 1,
                  "section": "A",
                  "recalculateFee": true
                }
                """;

        mockMvc.perform(put("/api/v1/students/{id}/enrolments/2026-27", studentId).with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transferBody))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("FEE_BELOW_PAID_AMOUNT"));
    }

    @Test
    void studentProfileGetAndPatch() throws Exception {
        Integer studentId = enrolQuick("Tanvi", 2, "A");

        mockMvc.perform(get("/api/v1/students/{id}", studentId).with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Tanvi"));

        mockMvc.perform(patch("/api/v1/students/{id}", studentId).with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "middleName": "Rani", "lastName": "Iyer" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Tanvi"))
                .andExpect(jsonPath("$.middleName").value("Rani"))
                .andExpect(jsonPath("$.lastName").value("Iyer"))
                .andExpect(jsonPath("$.updatedOn").exists());

        mockMvc.perform(patch("/api/v1/students/{id}", studentId).with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "firstName": "   " }
                                """))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("INVALID_FIRST_NAME"));

        mockMvc.perform(get("/api/v1/students/999999").with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("STUDENT_NOT_FOUND"));
    }
}
