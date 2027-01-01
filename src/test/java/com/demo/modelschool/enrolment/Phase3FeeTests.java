package com.demo.modelschool.enrolment;

import com.demo.modelschool.enrolment.internal.entity.StudentFee;
import com.demo.modelschool.enrolment.internal.repository.StudentFeeRepository;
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

import java.time.LocalDate;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:phase3-tests;DB_CLOSE_DELAY=-1")
@Transactional
class Phase3FeeTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private StudentFeeRepository studentFeeRepository;

    private Integer enrol(String firstName, int standardId, String section, String feeJson) throws Exception {
        return enrol(firstName, null, null, standardId, section, feeJson);
    }

    private Integer enrol(String firstName, String email, String phoneNumber, int standardId, String section, String feeJson) throws Exception {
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
                  "enrolment": { "academicYear": "2026-27", "standardId": %d, "section": "%s" }%s
                }
                """.formatted(firstName, contactJson, standardId, section, feeJson == null ? "" : ", \"fee\": " + feeJson);
        MvcResult result = mockMvc.perform(post("/api/v1/enrolments").with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.studentId");
    }

    @Test
    void recordInstalmentsAutoNumbersClearsDueDateAndRejectsOverpayment() throws Exception {
        Integer studentId = enrol("Aarav", 1, "A", """
                { "initialPayment": 10000.00, "nextInstalmentOn": "2027-02-01" }
                """); // Grade 8 = 25000

        mockMvc.perform(get("/api/v1/students/{id}/enrolments/2026-27/fee", studentId).with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalFees").value(25000.00))
                .andExpect(jsonPath("$.totalPaid").value(10000.00))
                .andExpect(jsonPath("$.dueAmount").value(15000.00))
                .andExpect(jsonPath("$.isCleared").value(false))
                .andExpect(jsonPath("$.instalments", hasSize(1)));

        // Overpayment -> 422
        mockMvc.perform(post("/api/v1/students/{id}/enrolments/2026-27/fee/instalments", studentId).with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "amountPaid": 16000.00 }
                                """))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("OVERPAYMENT"));

        // Instalment #2 (partial)
        mockMvc.perform(post("/api/v1/students/{id}/enrolments/2026-27/fee/instalments", studentId).with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "amountPaid": 5000.00, "nextInstalmentOn": "2027-03-01", "remarks": "UPI transfer" }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalPaid").value(15000.00))
                .andExpect(jsonPath("$.dueAmount").value(10000.00))
                .andExpect(jsonPath("$.nextInstalmentOn").value("2027-03-01"))
                .andExpect(jsonPath("$.instalments", hasSize(2)))
                .andExpect(jsonPath("$.instalments[1].instalmentNo").value(2))
                .andExpect(jsonPath("$.remarks", containsString("Instalment #2")));

        // Instalment #3 (clears balance -> clears nextInstalmentOn)
        mockMvc.perform(post("/api/v1/students/{id}/enrolments/2026-27/fee/instalments", studentId).with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "amountPaid": 10000.00, "nextInstalmentOn": "2027-04-01" }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.dueAmount").value(0))
                .andExpect(jsonPath("$.isCleared").value(true))
                .andExpect(jsonPath("$.nextInstalmentOn").value(nullValue()))
                .andExpect(jsonPath("$.instalments[2].instalmentNo").value(3));

        // Further payment -> 422 FEE_ALREADY_CLEARED
        mockMvc.perform(post("/api/v1/students/{id}/enrolments/2026-27/fee/instalments", studentId).with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "amountPaid": 100.00 }
                                """))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("FEE_ALREADY_CLEARED"));
    }

    @Test
    void updateFeeRecalculatesOverridesAndEnforcesPaidFloor() throws Exception {
        Integer studentId = enrol("Diya", 1, "B", """
                { "initialPayment": 15000.00 }
                """); // Grade 8 = 25000

        // Add Sports (4000) without recalculating yet
        mockMvc.perform(post("/api/v1/students/{id}/enrolments/2026-27/activities", studentId).with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "activityIds": [1], "recalculateFee": false }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.feeDetails.totalFees").value(25000.00));

        // Recalculate via PUT .../fee (no totalFees) -> 29000
        mockMvc.perform(put("/api/v1/students/{id}/enrolments/2026-27/fee", studentId).with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalFees").value(29000.00))
                .andExpect(jsonPath("$.dueAmount").value(14000.00))
                .andExpect(jsonPath("$.manualFeeOverride").value(false));

        // Manual override below paid (14000 < 15000) -> 422
        mockMvc.perform(put("/api/v1/students/{id}/enrolments/2026-27/fee", studentId).with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "totalFees": 14000.00 }
                                """))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("FEE_BELOW_PAID_AMOUNT"));

        // Manual override equal to paid -> cleared
        mockMvc.perform(put("/api/v1/students/{id}/enrolments/2026-27/fee", studentId).with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "totalFees": 15000.00, "remarks": "Full waiver on balance" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalFees").value(15000.00))
                .andExpect(jsonPath("$.manualFeeOverride").value(true))
                .andExpect(jsonPath("$.isCleared").value(true))
                .andExpect(jsonPath("$.remarks", containsString("Manual fee override")));
    }

    @Test
    void pendingFeesReportExcludesClearedAndFiltersOverdue() throws Exception {
        enrol("ClearedStudent", 1, "A", """
                { "initialPayment": 25000.00 }
                """);
        enrol("UpcomingStudent", 1, "A", """
                { "initialPayment": 5000.00, "nextInstalmentOn": "2027-06-01" }
                """);
        Integer overdueStudent = enrol("OverdueStudent", "overdue@modelschool.edu", "9845000333", 2, "A", """
                { "initialPayment": 10000.00 }
                """);

        StudentFee overdueFee = studentFeeRepository
                .findByStudentIdAndAcademicYear(overdueStudent, "2026-27")
                .orElseThrow();
        overdueFee.setNextInstalmentOn(LocalDate.now().minusDays(5));
        studentFeeRepository.saveAndFlush(overdueFee);

        mockMvc.perform(get("/api/v1/fees/pending").with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN"))).param("academicYear", "2026-27"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));

        mockMvc.perform(get("/api/v1/fees/pending").with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .param("academicYear", "2026-27")
                        .param("overdueOnly", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].firstName").value("OverdueStudent"))
                .andExpect(jsonPath("$.content[0].email").value("overdue@modelschool.edu"))
                .andExpect(jsonPath("$.content[0].phoneNumber").value("9845000333"))
                .andExpect(jsonPath("$.content[0].dueAmount").value(18000.00))
                .andExpect(jsonPath("$.content[0].overdue").value(true));
    }

    @Test
    void phase3EndpointsDocumentedInSwagger() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/students/{studentId}/enrolments/{academicYear}/fee'].get").exists())
                .andExpect(jsonPath("$.paths['/api/v1/students/{studentId}/enrolments/{academicYear}/fee'].put").exists())
                .andExpect(jsonPath("$.paths['/api/v1/students/{studentId}/enrolments/{academicYear}/fee/instalments'].post").exists())
                .andExpect(jsonPath("$.paths['/api/v1/fees/pending'].get").exists());
    }
}
