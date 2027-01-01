package com.demo.modelschool.enrolment;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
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
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:enrolment-tests;DB_CLOSE_DELAY=-1")
@Transactional
class EnrolmentControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void quickEnrolmentAutoGeneratesStandardFee() throws Exception {
        String body = """
                {
                  "student": {
                    "firstName": "Aarav",
                    "lastName": "Sharma"
                  },
                  "enrolment": {
                    "academicYear": "2026-27",
                    "standardId": 3,
                    "section": "A"
                  }
                }
                """;

        mockMvc.perform(post("/api/v1/enrolments").with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/v1/students/")))
                .andExpect(jsonPath("$.firstName").value("Aarav"))
                .andExpect(jsonPath("$.email").value(nullValue()))
                .andExpect(jsonPath("$.phoneNumber").value(nullValue()))
                .andExpect(jsonPath("$.studentClass.standardName").value("Grade 10"))
                .andExpect(jsonPath("$.feeDetails.totalFees").value(32000.00))
                .andExpect(jsonPath("$.feeDetails.manualFeeOverride").value(false))
                .andExpect(jsonPath("$.feeDetails.totalPaid").value(0))
                .andExpect(jsonPath("$.feeDetails.dueAmount").value(32000.00))
                .andExpect(jsonPath("$.feeDetails.isCleared").value(false))
                .andExpect(jsonPath("$.readiness.hasGuardian").value(false))
                .andExpect(jsonPath("$.readiness.feeStatus").value("UNPAID"))
                .andExpect(jsonPath("$.readiness.pendingSteps", hasItem("GUARDIAN_DETAILS")));
    }

    @Test
    void fullEnrolmentCalculatesFeeAndRecordsInitialPayment() throws Exception {
        String body = """
                {
                  "student": {
                    "firstName": "Diya",
                    "middleName": "Kumari",
                    "lastName": "Patel",
                    "email": "Diya.Patel@Example.COM",
                    "phoneNumber": "+91 98450-12345"
                  },
                  "enrolment": {
                    "academicYear": "2026-27",
                    "standardId": 3,
                    "section": "A"
                  },
                  "guardians": [
                    {
                      "relationshipName": "FATHER",
                      "newGuardian": {
                        "name": "Ramesh Patel",
                        "phoneNumber": "9845012345",
                        "addressLine1": "12 MG Road",
                        "district": "Bengaluru Urban",
                        "state": "Karnataka",
                        "pinCode": "560001"
                      }
                    }
                  ],
                  "activityIds": [1, 2],
                  "scholarshipIds": [1],
                  "fee": {
                    "initialPayment": 10000.00,
                    "nextInstalmentOn": "2027-01-15",
                    "remarks": "Admission payment"
                  }
                }
                """;

        // Grade 10 (32000) + Sports (4000) + Yoga (2500) - Merit Scholarship (5000) = 33500
        mockMvc.perform(post("/api/v1/enrolments").with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("diya.patel@example.com"))
                .andExpect(jsonPath("$.phoneNumber").value("+919845012345"))
                .andExpect(jsonPath("$.guardians", hasSize(1)))
                .andExpect(jsonPath("$.activities", hasSize(2)))
                .andExpect(jsonPath("$.scholarships", hasSize(1)))
                .andExpect(jsonPath("$.feeDetails.totalFees").value(33500.00))
                .andExpect(jsonPath("$.feeDetails.totalPaid").value(10000.00))
                .andExpect(jsonPath("$.feeDetails.dueAmount").value(23500.00))
                .andExpect(jsonPath("$.feeDetails.instalments[0].instalmentNo").value(1))
                .andExpect(jsonPath("$.readiness.hasGuardian").value(true))
                .andExpect(jsonPath("$.readiness.feeStatus").value("PARTIALLY_PAID"))
                .andExpect(jsonPath("$.readiness.pendingSteps", hasSize(0)));
    }

    @Test
    void manualFeeOverrideIsPersistedAndFullPaymentClearsNextInstalmentDate() throws Exception {
        String body = """
                {
                  "student": {
                    "firstName": "Kabir"
                  },
                  "enrolment": {
                    "academicYear": "2026-27",
                    "standardId": 1,
                    "section": "B"
                  },
                  "fee": {
                    "totalFees": 20000.00,
                    "initialPayment": 20000.00,
                    "nextInstalmentOn": "2027-01-15",
                    "remarks": "Principal waiver"
                  }
                }
                """;

        mockMvc.perform(post("/api/v1/enrolments").with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.feeDetails.totalFees").value(20000.00))
                .andExpect(jsonPath("$.feeDetails.manualFeeOverride").value(true))
                .andExpect(jsonPath("$.feeDetails.dueAmount").value(0))
                .andExpect(jsonPath("$.feeDetails.isCleared").value(true))
                .andExpect(jsonPath("$.feeDetails.nextInstalmentOn").value(nullValue()))
                .andExpect(jsonPath("$.feeDetails.remarks", containsString("Manual fee override")))
                .andExpect(jsonPath("$.readiness.feeStatus").value("CLEARED"));
    }

    @Test
    void duplicateGuardianReturnsConflict() throws Exception {
        String first = """
                {
                  "student": { "firstName": "Rohan" },
                  "enrolment": { "academicYear": "2026-27", "standardId": 2, "section": "A" },
                  "guardians": [
                    {
                      "relationshipName": "FATHER",
                      "newGuardian": {
                        "name": "Suresh Verma",
                        "phoneNumber": "9900112233",
                        "addressLine1": "45 Park Street",
                        "district": "Pune",
                        "state": "Maharashtra",
                        "pinCode": "411001"
                      }
                    }
                  ]
                }
                """;

        mockMvc.perform(post("/api/v1/enrolments").with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(first))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/enrolments").with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(first))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("GUARDIAN_ALREADY_EXISTS"));
    }

    @Test
    void validationErrorsReturnBadRequestWithFieldDetails() throws Exception {
        String invalid = """
                {
                  "student": { "firstName": "   " },
                  "enrolment": { "academicYear": "2026-2027", "standardId": -1, "section": "" },
                  "guardians": [
                    {
                      "guardianId": 1,
                      "relationshipName": "FATHER",
                      "newGuardian": {
                        "name": "Test Parent",
                        "phoneNumber": "abc",
                        "addressLine1": "Line 1",
                        "district": "City",
                        "state": "State",
                        "pinCode": "12"
                      }
                    }
                  ],
                  "fee": {
                    "totalFees": -100.00,
                    "initialPayment": 0.00
                  }
                }
                """;

        mockMvc.perform(post("/api/v1/enrolments").with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalid))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors['student.firstName']").exists())
                .andExpect(jsonPath("$.errors['enrolment.academicYear']").exists())
                .andExpect(jsonPath("$.errors['enrolment.standardId']").exists())
                .andExpect(jsonPath("$.errors['fee.totalFees']").exists())
                .andExpect(jsonPath("$.errors['fee.initialPayment']").exists());
    }

    @Test
    void overpaymentReturnsUnprocessableContent() throws Exception {
        String body = """
                {
                  "student": { "firstName": "Meera" },
                  "enrolment": { "academicYear": "2026-27", "standardId": 1, "section": "A" },
                  "fee": {
                    "totalFees": 10000.00,
                    "initialPayment": 12000.00
                  }
                }
                """;

        mockMvc.perform(post("/api/v1/enrolments").with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("OVERPAYMENT"));
    }

    @Test
    void missingClassReturnsNotFound() throws Exception {
        String body = """
                {
                  "student": { "firstName": "Vihaan" },
                  "enrolment": { "academicYear": "2026-27", "standardId": 1, "section": "Z" }
                }
                """;

        mockMvc.perform(post("/api/v1/enrolments").with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("STUDENT_CLASS_NOT_FOUND"));
    }

    @Test
    void swaggerOpenApiEndpointsAreAvailable() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/enrolments'].post").exists());

        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }
}
