package com.demo.modelschool.academic.internal.service;

import com.demo.modelschool.academic.internal.dto.CreateTeacherRequest;
import com.demo.modelschool.academic.internal.dto.TeacherAssignmentsResponse;
import com.demo.modelschool.academic.internal.dto.TeacherProfileWithAssignmentsResponse;
import com.demo.modelschool.academic.internal.dto.TeacherResponse;
import com.demo.modelschool.academic.internal.dto.UpdateTeacherRequest;
import com.demo.modelschool.academic.internal.entity.Teacher;
import com.demo.modelschool.academic.internal.entity.TeacherStatus;
import com.demo.modelschool.academic.internal.repository.TeacherRepository;
import com.demo.modelschool.common.ApiException;
import com.demo.modelschool.common.ContactNormalizer;
import com.demo.modelschool.common.PageResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TeacherService {

    private final TeacherRepository teacherRepository;
    private final TeacherAssignmentService teacherAssignmentService;

    @Transactional
    public TeacherResponse create(CreateTeacherRequest request) {
        String employeeId = trimToNull(request.employeeId());
        String email = ContactNormalizer.normalizeEmail(request.email());
        String phone = ContactNormalizer.normalizePhone(request.phoneNumber());

        if (employeeId != null && teacherRepository.existsByEmployeeId(employeeId)) {
            throw ApiException.conflict("TEACHER_EMPLOYEE_ID_EXISTS",
                    "A teacher with employeeId '" + employeeId + "' already exists.");
        }
        if (email != null && teacherRepository.existsByEmail(email)) {
            throw ApiException.conflict("TEACHER_EMAIL_EXISTS",
                    "A teacher with email '" + email + "' already exists.");
        }
        if (phone != null && teacherRepository.existsByPhoneNumber(phone)) {
            throw ApiException.conflict("TEACHER_PHONE_EXISTS",
                    "A teacher with phoneNumber '" + phone + "' already exists.");
        }

        Teacher teacher = new Teacher();
        teacher.setEmployeeId(employeeId);
        teacher.setFirstName(request.firstName().trim());
        teacher.setMiddleName(trimToNull(request.middleName()));
        teacher.setLastName(trimToNull(request.lastName()));
        teacher.setEmail(email);
        teacher.setPhoneNumber(phone);
        teacher.setQualification(trimToNull(request.qualification()));
        teacher.setJoinedOn(request.joinedOn());
        teacher.setStatus(TeacherStatus.ACTIVE);

        return TeacherResponse.from(teacherRepository.saveAndFlush(teacher));
    }

    @Transactional(readOnly = true)
    public PageResponse<TeacherResponse> search(
            String query,
            TeacherStatus status,
            boolean includeInactive,
            Boolean accountLinked,
            Pageable pageable
    ) {
        Page<TeacherResponse> page = teacherRepository.search(
                trimToNull(query), status, includeInactive, accountLinked, pageable
        ).map(TeacherResponse::from);
        return PageResponse.from(page);
    }

    @Transactional(readOnly = true)
    public TeacherResponse getById(Integer teacherId) {
        return TeacherResponse.from(requireTeacher(teacherId));
    }

    @Transactional(readOnly = true)
    public TeacherProfileWithAssignmentsResponse getMyProfile(Integer userId, String academicYear) {
        if (userId == null) {
            throw ApiException.notFound("TEACHER_PROFILE_NOT_LINKED",
                    "Authenticated user does not have a linked teacher profile.");
        }
        Teacher teacher = teacherRepository.findByUserId(userId)
                .orElseThrow(() -> ApiException.notFound("TEACHER_PROFILE_NOT_LINKED",
                        "No teacher profile is linked to userId=" + userId + "."));
        TeacherAssignmentsResponse assignments = teacherAssignmentService.getAssignmentsForTeacher(teacher.getId(), academicYear);
        return new TeacherProfileWithAssignmentsResponse(TeacherResponse.from(teacher), assignments);
    }

    @Transactional
    public TeacherResponse update(Integer teacherId, UpdateTeacherRequest request) {
        Teacher teacher = requireTeacher(teacherId);

        if (request.employeeId() != null) {
            String empId = trimToNull(request.employeeId());
            if (empId != null && !empId.equals(teacher.getEmployeeId()) && teacherRepository.existsByEmployeeId(empId)) {
                throw ApiException.conflict("TEACHER_EMPLOYEE_ID_EXISTS",
                        "A teacher with employeeId '" + empId + "' already exists.");
            }
            teacher.setEmployeeId(empId);
        }
        if (request.firstName() != null) {
            String firstName = request.firstName().trim();
            if (firstName.isEmpty()) {
                throw ApiException.unprocessable("INVALID_FIRST_NAME", "firstName cannot be blank.");
            }
            teacher.setFirstName(firstName);
        }
        if (request.middleName() != null) {
            teacher.setMiddleName(trimToNull(request.middleName()));
        }
        if (request.lastName() != null) {
            teacher.setLastName(trimToNull(request.lastName()));
        }
        if (request.email() != null) {
            String email = ContactNormalizer.normalizeEmail(request.email());
            if (email != null && !email.equals(teacher.getEmail()) && teacherRepository.existsByEmail(email)) {
                throw ApiException.conflict("TEACHER_EMAIL_EXISTS",
                        "A teacher with email '" + email + "' already exists.");
            }
            teacher.setEmail(email);
        }
        if (request.phoneNumber() != null) {
            String phone = ContactNormalizer.normalizePhone(request.phoneNumber());
            if (phone != null && !phone.equals(teacher.getPhoneNumber()) && teacherRepository.existsByPhoneNumber(phone)) {
                throw ApiException.conflict("TEACHER_PHONE_EXISTS",
                        "A teacher with phoneNumber '" + phone + "' already exists.");
            }
            teacher.setPhoneNumber(phone);
        }
        if (request.qualification() != null) {
            teacher.setQualification(trimToNull(request.qualification()));
        }
        if (request.joinedOn() != null) {
            teacher.setJoinedOn(request.joinedOn());
        }
        if (request.status() != null) {
            teacher.setStatus(request.status());
        }

        return TeacherResponse.from(teacherRepository.saveAndFlush(teacher));
    }

    @Transactional
    public void softDelete(Integer teacherId) {
        Teacher teacher = requireTeacher(teacherId);
        teacher.setStatus(TeacherStatus.INACTIVE);
        teacherRepository.saveAndFlush(teacher);
    }

    Teacher requireTeacher(Integer teacherId) {
        return teacherRepository.findById(teacherId)
                .orElseThrow(() -> ApiException.notFound("TEACHER_NOT_FOUND",
                        "Teacher id=" + teacherId + " does not exist."));
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
