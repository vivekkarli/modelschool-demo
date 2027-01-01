package com.demo.modelschool.academic.internal.service;

import com.demo.modelschool.academic.internal.dto.AssignClassTeacherRequest;
import com.demo.modelschool.academic.internal.dto.AssignSubjectRequest;
import com.demo.modelschool.academic.internal.dto.ClassTeachersResponse;
import com.demo.modelschool.academic.internal.dto.ClassTeachersResponse.ClassSubjectTeacherSummary;
import com.demo.modelschool.academic.internal.dto.TeacherAssignmentsResponse;
import com.demo.modelschool.academic.internal.dto.TeacherAssignmentsResponse.AssignedClassSummary;
import com.demo.modelschool.academic.internal.dto.TeacherAssignmentsResponse.SubjectAllocationSummary;
import com.demo.modelschool.academic.internal.dto.TeacherSummaryResponse;
import com.demo.modelschool.academic.internal.entity.StandardSubjectId;
import com.demo.modelschool.academic.internal.entity.StudentClass;
import com.demo.modelschool.academic.internal.entity.Subject;
import com.demo.modelschool.academic.internal.entity.Teacher;
import com.demo.modelschool.academic.internal.entity.TeacherStatus;
import com.demo.modelschool.academic.internal.entity.TeacherSubjectAllocation;
import com.demo.modelschool.academic.internal.repository.StandardSubjectRepository;
import com.demo.modelschool.academic.internal.repository.StudentClassRepository;
import com.demo.modelschool.academic.internal.repository.SubjectRepository;
import com.demo.modelschool.academic.internal.repository.TeacherRepository;
import com.demo.modelschool.academic.internal.repository.TeacherSubjectAllocationRepository;
import com.demo.modelschool.common.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TeacherAssignmentService {

    private final TeacherRepository teacherRepository;
    private final StudentClassRepository studentClassRepository;
    private final SubjectRepository subjectRepository;
    private final StandardSubjectRepository standardSubjectRepository;
    private final TeacherSubjectAllocationRepository allocationRepository;

    @Transactional
    public ClassTeachersResponse assignClassTeacher(Integer classId, AssignClassTeacherRequest request) {
        StudentClass studentClass = requireClass(classId);
        Teacher teacher = requireActiveTeacher(request.teacherId());
        studentClass.setClassTeacher(teacher);
        studentClassRepository.saveAndFlush(studentClass);
        return buildClassTeachersResponse(studentClass);
    }

    @Transactional
    public void removeClassTeacher(Integer classId) {
        StudentClass studentClass = requireClass(classId);
        studentClass.setClassTeacher(null);
        studentClassRepository.saveAndFlush(studentClass);
    }

    @Transactional(readOnly = true)
    public ClassTeachersResponse getClassTeachers(Integer classId) {
        return buildClassTeachersResponse(requireClass(classId));
    }

    @Transactional
    public SubjectAllocationSummary assignSubject(Integer teacherId, AssignSubjectRequest request) {
        Teacher teacher = requireActiveTeacher(teacherId);
        StudentClass studentClass = requireClass(request.studentClassId());
        Subject subject = subjectRepository.findById(request.subjectId())
                .orElseThrow(() -> ApiException.notFound("SUBJECT_NOT_FOUND",
                        "Subject id=" + request.subjectId() + " does not exist."));

        Integer standardId = studentClass.getStandard().getId();
        if (!standardSubjectRepository.existsById(new StandardSubjectId(standardId, subject.getId()))) {
            throw ApiException.unprocessable("SUBJECT_NOT_IN_STANDARD",
                    "Subject '" + subject.getName() + "' is not part of the curriculum for '"
                            + studentClass.getStandard().getName() + "'.");
        }

        if (allocationRepository.existsByStudentClassIdAndSubjectId(studentClass.getId(), subject.getId())) {
            throw ApiException.conflict("SUBJECT_ALREADY_ASSIGNED",
                    "Subject '" + subject.getName() + "' is already assigned to a teacher for class id="
                            + studentClass.getId() + ".");
        }

        TeacherSubjectAllocation allocation = new TeacherSubjectAllocation();
        allocation.setTeacher(teacher);
        allocation.setStudentClass(studentClass);
        allocation.setStandardId(standardId);
        allocation.setSubject(subject);
        allocation = allocationRepository.saveAndFlush(allocation);

        return toAllocationSummary(allocation);
    }

    @Transactional
    public void removeSubjectAssignment(Integer teacherId, Integer assignmentId) {
        TeacherSubjectAllocation allocation = allocationRepository.findByIdAndTeacherId(assignmentId, teacherId)
                .orElseThrow(() -> ApiException.notFound("ASSIGNMENT_NOT_FOUND",
                        "Subject assignment id=" + assignmentId + " not found for teacherId=" + teacherId + "."));
        allocationRepository.delete(allocation);
        allocationRepository.flush();
    }

    @Transactional(readOnly = true)
    public TeacherAssignmentsResponse getAssignmentsForTeacher(Integer teacherId, String academicYear) {
        if (!teacherRepository.existsById(teacherId)) {
            throw ApiException.notFound("TEACHER_NOT_FOUND", "Teacher id=" + teacherId + " does not exist.");
        }
        String yearFilter = blankToNull(academicYear);

        List<AssignedClassSummary> classTeacherOf = studentClassRepository.findByClassTeacherId(teacherId, yearFilter)
                .stream()
                .map(sc -> new AssignedClassSummary(
                        sc.getId(),
                        sc.getAcademicYear().getName(),
                        sc.getStandard().getId(),
                        sc.getStandard().getName(),
                        sc.getSection()
                ))
                .toList();

        List<SubjectAllocationSummary> subjectAllocations = allocationRepository.findByTeacherId(teacherId, yearFilter)
                .stream()
                .map(this::toAllocationSummary)
                .toList();

        return new TeacherAssignmentsResponse(teacherId, classTeacherOf, subjectAllocations);
    }

    private ClassTeachersResponse buildClassTeachersResponse(StudentClass sc) {
        List<ClassSubjectTeacherSummary> subjectTeachers = allocationRepository.findByStudentClassId(sc.getId())
                .stream()
                .map(a -> new ClassSubjectTeacherSummary(
                        a.getId(),
                        a.getSubject().getId(),
                        a.getSubject().getName(),
                        TeacherSummaryResponse.from(a.getTeacher())
                ))
                .toList();

        return new ClassTeachersResponse(
                sc.getId(),
                sc.getAcademicYear().getName(),
                sc.getStandard().getId(),
                sc.getStandard().getName(),
                sc.getSection(),
                TeacherSummaryResponse.from(sc.getClassTeacher()),
                subjectTeachers
        );
    }

    private SubjectAllocationSummary toAllocationSummary(TeacherSubjectAllocation a) {
        StudentClass sc = a.getStudentClass();
        return new SubjectAllocationSummary(
                a.getId(),
                sc.getId(),
                sc.getAcademicYear().getName(),
                sc.getStandard().getId(),
                sc.getStandard().getName(),
                sc.getSection(),
                a.getSubject().getId(),
                a.getSubject().getName()
        );
    }

    private Teacher requireActiveTeacher(Integer teacherId) {
        Teacher teacher = teacherRepository.findById(teacherId)
                .orElseThrow(() -> ApiException.notFound("TEACHER_NOT_FOUND",
                        "Teacher id=" + teacherId + " does not exist."));
        if (teacher.getStatus() != TeacherStatus.ACTIVE) {
            throw ApiException.unprocessable("TEACHER_INACTIVE",
                    "Teacher id=" + teacherId + " has status '" + teacher.getStatus()
                            + "' and cannot receive new assignments.");
        }
        return teacher;
    }

    private StudentClass requireClass(Integer classId) {
        return studentClassRepository.findDetailedById(classId)
                .orElseThrow(() -> ApiException.notFound("STUDENT_CLASS_NOT_FOUND",
                        "Class id=" + classId + " does not exist."));
    }

    private String blankToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
