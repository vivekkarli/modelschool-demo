package com.demo.modelschool.academic;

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
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:phase7-teacher-tests;DB_CLOSE_DELAY=-1")
@Transactional
class Phase7TeacherTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AcademicApi academicApi;

    @Test
    void createSearchUpdateAndSoftDeleteTeacher() throws Exception {
        String body = """
                {
                  "employeeId": "EMP-101",
                  "firstName": "Meena",
                  "middleName": "Rani",
                  "lastName": "Kulkarni",
                  "email": "Meena.Kulkarni@ModelSchool.EDU",
                  "phoneNumber": "+91 98450-10101",
                  "qualification": "M.Sc Biology, B.Ed",
                  "joinedOn": "2026-06-01"
                }
                """;

        MvcResult created = mockMvc.perform(post("/api/v1/teachers")
                        .with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.employeeId").value("EMP-101"))
                .andExpect(jsonPath("$.email").value("meena.kulkarni@modelschool.edu"))
                .andExpect(jsonPath("$.phoneNumber").value("+919845010101"))
                .andExpect(jsonPath("$.qualification").value("M.Sc Biology, B.Ed"))
                .andExpect(jsonPath("$.joinedOn").value("2026-06-01"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.accountLinked").value(false))
                .andReturn();

        Integer teacherId = JsonPath.read(created.getResponse().getContentAsString(), "$.id");

        // Duplicate employeeId -> 409
        mockMvc.perform(post("/api/v1/teachers")
                        .with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TEACHER_EMPLOYEE_ID_EXISTS"));

        // Search finds newly created teacher (5 seeded + 1 created = 6)
        mockMvc.perform(get("/api/v1/teachers")
                        .with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(6));

        // Partial update
        mockMvc.perform(patch("/api/v1/teachers/{id}", teacherId)
                        .with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "qualification": "Ph.D Biology", "status": "ON_LEAVE" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.qualification").value("Ph.D Biology"))
                .andExpect(jsonPath("$.status").value("ON_LEAVE"));

        // Soft delete -> status INACTIVE
        mockMvc.perform(delete("/api/v1/teachers/{id}", teacherId)
                        .with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN"))))
                .andExpect(status().isNoContent());

        // Excluded by default, included when includeInactive=true
        mockMvc.perform(get("/api/v1/teachers")
                        .with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(5));

        mockMvc.perform(get("/api/v1/teachers")
                        .with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .param("includeInactive", "true")
                        .param("query", "EMP-101"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].status").value("INACTIVE"));

        // Inactive teacher cannot receive class teacher or subject assignments
        mockMvc.perform(put("/api/v1/classes/1/class-teacher")
                        .with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "teacherId": %d }
                                """.formatted(teacherId)))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("TEACHER_INACTIVE"));
    }

    @Test
    void multipleClassTeacherAndSubjectAllocationsWithCurriculumValidation() throws Exception {
        // Teacher #1 can be class teacher for BOTH Grade 8 A (id=1) and Grade 8 B (id=2) in 2026-27
        mockMvc.perform(put("/api/v1/classes/1/class-teacher")
                        .with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "teacherId": 1 }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.classTeacher.id").value(1))
                .andExpect(jsonPath("$.classTeacher.email").value("rajesh.sharma@modelschool.edu"))
                .andExpect(jsonPath("$.classTeacher.phoneNumber").value("9845001001"));

        mockMvc.perform(put("/api/v1/classes/2/class-teacher")
                        .with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "teacherId": 1 }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.classTeacher.id").value(1));

        // Assign Mathematics (subjectId=1) in Grade 8 A (classId=1) and Physics (subjectId=2) in Grade 9 A (classId=3)
        MvcResult a1 = mockMvc.perform(post("/api/v1/teachers/1/assignments")
                        .with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "studentClassId": 1, "subjectId": 1 }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.subjectName").value("Mathematics"))
                .andReturn();
        Integer assignmentId = JsonPath.read(a1.getResponse().getContentAsString(), "$.assignmentId");

        mockMvc.perform(post("/api/v1/teachers/1/assignments")
                        .with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "studentClassId": 3, "subjectId": 2 }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.subjectName").value("Physics"));

        // Duplicate (class=1, subject=1) -> 409
        mockMvc.perform(post("/api/v1/teachers/2/assignments")
                        .with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "studentClassId": 1, "subjectId": 1 }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SUBJECT_ALREADY_ASSIGNED"));

        // Biology (subjectId=4) is NOT in Grade 8 curriculum (standardId=1) -> 422
        mockMvc.perform(post("/api/v1/teachers/1/assignments")
                        .with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "studentClassId": 1, "subjectId": 4 }
                                """))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("SUBJECT_NOT_IN_STANDARD"));

        // Verify teacher assignments view
        mockMvc.perform(get("/api/v1/teachers/1/assignments")
                        .with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .param("academicYear", "2026-27"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.classTeacherOf", hasSize(2)))
                .andExpect(jsonPath("$.subjectAllocations", hasSize(2)));

        // Verify class teachers view
        mockMvc.perform(get("/api/v1/classes/1/teachers")
                        .with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.classTeacher.id").value(1))
                .andExpect(jsonPath("$.subjectTeachers", hasSize(1)))
                .andExpect(jsonPath("$.subjectTeachers[0].teacher.id").value(1));

        // Remove subject assignment & class teacher
        mockMvc.perform(delete("/api/v1/teachers/1/assignments/{assignmentId}", assignmentId)
                        .with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN"))))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/v1/classes/1/class-teacher")
                        .with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN"))))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/classes/1/teachers")
                        .with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.classTeacher").value(nullValue()))
                .andExpect(jsonPath("$.subjectTeachers", hasSize(0)));
    }

    @Test
    void teacherMeAndClassRosterIncludeBasicContactDetails() throws Exception {
        // Unlinked user -> 404
        mockMvc.perform(get("/api/v1/teachers/me")
                        .with(jwt().jwt(j -> j.subject("nobody@modelschool.edu").claim("role", "TEACHER").claim("uid", 999))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TEACHER_PROFILE_NOT_LINKED"));

        // Link teacher #1 to user_id = 42 and assign class teacher for class #1
        academicApi.linkTeacherAccount(1, 42);
        mockMvc.perform(put("/api/v1/classes/1/class-teacher")
                        .with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "teacherId": 1 }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/teachers/me")
                        .with(jwt().jwt(j -> j.subject("rajesh.sharma@modelschool.edu").claim("role", "TEACHER").claim("uid", 42)))
                        .param("academicYear", "2026-27"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profile.id").value(1))
                .andExpect(jsonPath("$.profile.email").value("rajesh.sharma@modelschool.edu"))
                .andExpect(jsonPath("$.profile.phoneNumber").value("9845001001"))
                .andExpect(jsonPath("$.profile.accountLinked").value(true))
                .andExpect(jsonPath("$.assignments.classTeacherOf", hasSize(1)));

        // Enrol a student in Grade 8 A (classId=1) and fetch roster
        mockMvc.perform(post("/api/v1/enrolments")
                        .with(jwt().jwt(j -> j.subject("admin@modelschool.edu").claim("role", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "student": {
                                    "firstName": "Kiran",
                                    "lastName": "Rao",
                                    "email": "kiran.rao@modelschool.edu",
                                    "phoneNumber": "9845099888"
                                  },
                                  "enrolment": {
                                    "academicYear": "2026-27",
                                    "standardId": 1,
                                    "section": "A"
                                  }
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/classes/1/students")
                        .with(jwt().jwt(j -> j.subject("rajesh.sharma@modelschool.edu").claim("role", "TEACHER").claim("uid", 42))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.classId").value(1))
                .andExpect(jsonPath("$.standardName").value("Grade 8"))
                .andExpect(jsonPath("$.section").value("A"))
                .andExpect(jsonPath("$.enrolledCount").value(1))
                .andExpect(jsonPath("$.students[0].firstName").value("Kiran"))
                .andExpect(jsonPath("$.students[0].email").value("kiran.rao@modelschool.edu"))
                .andExpect(jsonPath("$.students[0].phoneNumber").value("9845099888"));
    }

    @Test
    void teacherEndpointsDocumentedInSwagger() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/teachers'].post").exists())
                .andExpect(jsonPath("$.paths['/api/v1/teachers'].get").exists())
                .andExpect(jsonPath("$.paths['/api/v1/teachers/me'].get").exists())
                .andExpect(jsonPath("$.paths['/api/v1/teachers/{teacherId}'].patch").exists())
                .andExpect(jsonPath("$.paths['/api/v1/teachers/{teacherId}'].delete").exists())
                .andExpect(jsonPath("$.paths['/api/v1/teachers/{teacherId}/assignments'].post").exists())
                .andExpect(jsonPath("$.paths['/api/v1/classes/{classId}/class-teacher'].put").exists())
                .andExpect(jsonPath("$.paths['/api/v1/classes/{classId}/teachers'].get").exists())
                .andExpect(jsonPath("$.paths['/api/v1/classes/{classId}/students'].get").exists());
    }
}
