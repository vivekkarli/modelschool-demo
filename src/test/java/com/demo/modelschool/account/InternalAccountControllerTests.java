package com.demo.modelschool.account;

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

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:account-internal-tests;DB_CLOSE_DELAY=-1",
        "internal.api-key=test-internal-key"
})
@Transactional
class InternalAccountControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void apiEndpointsRequireJwtAndInternalEndpointsRequireInternalKey() throws Exception {
        mockMvc.perform(get("/api/v1/enrolments"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/internal/accounts/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "userType": "TEACHER", "email": "rajesh.sharma@modelschool.edu" }
                                """))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/internal/accounts/verify")
                        .header("X-Internal-Key", "wrong-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "userType": "TEACHER", "email": "rajesh.sharma@modelschool.edu" }
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void verifyAndLinkTeacherSupportsOrMatchingNormalizationAndRaceProtection() throws Exception {
        // Seeded teacher #1: rajesh.sharma@modelschool.edu / 9845001001
        mockMvc.perform(post("/internal/accounts/verify")
                        .header("X-Internal-Key", "test-internal-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "userType": "TEACHER", "email": "  RAJESH.SHARMA@ModelSchool.edu " }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profileId").value(1))
                .andExpect(jsonPath("$.email").value("rajesh.sharma@modelschool.edu"))
                .andExpect(jsonPath("$.phoneNumber").value("9845001001"));

        // Match by formatted phoneNumber
        mockMvc.perform(post("/internal/accounts/verify")
                        .header("X-Internal-Key", "test-internal-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "userType": "TEACHER", "phoneNumber": "98450-01001" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profileId").value(1));

        // Mismatch: teacher #1 email + teacher #2 phone -> 409 IDENTIFIER_MISMATCH
        mockMvc.perform(post("/internal/accounts/verify")
                        .header("X-Internal-Key", "test-internal-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userType": "TEACHER",
                                  "email": "rajesh.sharma@modelschool.edu",
                                  "phoneNumber": "9845001002"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("IDENTIFIER_MISMATCH"));

        // Unknown -> 404 NOT_ENROLLED
        mockMvc.perform(post("/internal/accounts/verify")
                        .header("X-Internal-Key", "test-internal-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "userType": "TEACHER", "email": "stranger@example.com" }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_ENROLLED"));

        // Link once -> 204
        mockMvc.perform(put("/internal/accounts/link")
                        .header("X-Internal-Key", "test-internal-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "userType": "TEACHER", "profileId": 1, "userId": 99 }
                                """))
                .andExpect(status().isNoContent());

        // Second verify or link -> 409 ALREADY_REGISTERED
        mockMvc.perform(post("/internal/accounts/verify")
                        .header("X-Internal-Key", "test-internal-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "userType": "TEACHER", "email": "rajesh.sharma@modelschool.edu" }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ALREADY_REGISTERED"));
    }

    @Test
    void verifyAndLinkStudentAndGuardianAndAuditUsesJwtSubject() throws Exception {
        String body = """
                {
                  "student": {
                    "firstName": "Aarav",
                    "email": "Aarav.S@ModelSchool.edu",
                    "phoneNumber": "98450-99111"
                  },
                  "enrolment": { "academicYear": "2026-27", "standardId": 1, "section": "A" },
                  "guardians": [
                    {
                      "relationshipName": "FATHER",
                      "newGuardian": {
                        "name": "Ramesh S",
                        "email": "Ramesh.S@Example.com",
                        "phoneNumber": "98450 99222",
                        "addressLine1": "12 MG Road",
                        "district": "Bengaluru Urban",
                        "state": "Karnataka",
                        "pinCode": "560001"
                      }
                    }
                  ]
                }
                """;
        MvcResult result = mockMvc.perform(post("/api/v1/enrolments")
                        .with(jwt().jwt(j -> j.subject("principal@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        Integer studentId = JsonPath.read(result.getResponse().getContentAsString(), "$.studentId");
        Integer guardianId = JsonPath.read(result.getResponse().getContentAsString(), "$.guardians[0].id");

        // Auditing recorded the real JWT subject!
        mockMvc.perform(get("/api/v1/students/{id}", studentId)
                        .with(jwt().jwt(j -> j.subject("principal@modelschool.edu").claim("role", "ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.createdBy").value("principal@modelschool.edu"))
                .andExpect(jsonPath("$.email").value("aarav.s@modelschool.edu"))
                .andExpect(jsonPath("$.phoneNumber").value("9845099111"));

        // Verify student by phone
        mockMvc.perform(post("/internal/accounts/verify")
                        .header("X-Internal-Key", "test-internal-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "userType": "STUDENT", "phoneNumber": "9845099111" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profileId").value(studentId))
                .andExpect(jsonPath("$.email").value("aarav.s@modelschool.edu"));

        // Verify guardian by email
        mockMvc.perform(post("/internal/accounts/verify")
                        .header("X-Internal-Key", "test-internal-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "userType": "GUARDIAN", "email": "ramesh.s@example.com" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profileId").value(guardianId))
                .andExpect(jsonPath("$.phoneNumber").value("9845099222"));

        // Link both
        mockMvc.perform(put("/internal/accounts/link")
                        .header("X-Internal-Key", "test-internal-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "userType": "STUDENT", "profileId": %d, "userId": 101 }
                                """.formatted(studentId)))
                .andExpect(status().isNoContent());

        mockMvc.perform(put("/internal/accounts/link")
                        .header("X-Internal-Key", "test-internal-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "userType": "GUARDIAN", "profileId": %d, "userId": 102 }
                                """.formatted(guardianId)))
                .andExpect(status().isNoContent());
    }
}
