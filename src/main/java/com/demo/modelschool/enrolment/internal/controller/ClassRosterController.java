package com.demo.modelschool.enrolment.internal.controller;

import com.demo.modelschool.academic.AcademicApi;
import com.demo.modelschool.academic.ClassInfo;
import com.demo.modelschool.enrolment.internal.dto.ClassRosterResponse;
import com.demo.modelschool.enrolment.internal.dto.ClassRosterResponse.RosterStudent;
import com.demo.modelschool.enrolment.internal.entity.StudentEnrolment;
import com.demo.modelschool.enrolment.internal.repository.StudentEnrolmentRepository;
import com.demo.modelschool.student.StudentApi;
import com.demo.modelschool.student.StudentInfo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/classes/{classId}")
@RequiredArgsConstructor
@Tag(name = "Class Roster", description = "Enrolled students roster for a class")
public class ClassRosterController {

    private final AcademicApi academicApi;
    private final StudentApi studentApi;
    private final StudentEnrolmentRepository studentEnrolmentRepository;

    @GetMapping(value = "/students", produces = MediaType.APPLICATION_JSON_VALUE)
    @Transactional(readOnly = true)
    @Operation(summary = "List students enrolled in a class")
    public ClassRosterResponse getRoster(@PathVariable Integer classId) {
        ClassInfo sc = academicApi.getClassById(classId);
        List<StudentEnrolment> enrolments = studentEnrolmentRepository
                .findByIdAcademicYearAndStandardIdAndSectionOrderByIdStudentIdAsc(
                        sc.academicYear(), sc.standardId(), sc.section()
                );

        Set<Integer> studentIds = enrolments.stream()
                .map(e -> e.getId().getStudentId())
                .collect(Collectors.toSet());
        Map<Integer, StudentInfo> studentsById = studentApi.findStudentsByIds(studentIds);

        List<RosterStudent> students = enrolments.stream()
                .map(e -> {
                    Integer sid = e.getId().getStudentId();
                    StudentInfo s = studentsById.get(sid);
                    return new RosterStudent(
                            sid,
                            s != null ? s.firstName() : null,
                            s != null ? s.middleName() : null,
                            s != null ? s.lastName() : null,
                            s != null ? s.email() : null,
                            s != null ? s.phoneNumber() : null
                    );
                })
                .toList();

        return new ClassRosterResponse(
                sc.id(),
                sc.academicYear(),
                sc.standardId(),
                sc.standardName(),
                sc.section(),
                sc.capacity(),
                students.size(),
                students
        );
    }
}
