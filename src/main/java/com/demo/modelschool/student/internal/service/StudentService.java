package com.demo.modelschool.student.internal.service;

import com.demo.modelschool.common.ApiException;
import com.demo.modelschool.common.ContactNormalizer;
import com.demo.modelschool.student.internal.dto.StudentProfileResponse;
import com.demo.modelschool.student.internal.dto.UpdateStudentRequest;
import com.demo.modelschool.student.internal.entity.Student;
import com.demo.modelschool.student.internal.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class StudentService {

    private final StudentRepository studentRepository;

    @Transactional(readOnly = true)
    public StudentProfileResponse getProfile(Integer studentId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> ApiException.notFound("STUDENT_NOT_FOUND",
                        "Student id=" + studentId + " does not exist."));
        return StudentProfileResponse.from(student);
    }

    @Transactional
    public StudentProfileResponse updateProfile(Integer studentId, UpdateStudentRequest request) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> ApiException.notFound("STUDENT_NOT_FOUND",
                        "Student id=" + studentId + " does not exist."));

        if (request.firstName() != null) {
            String trimmed = request.firstName().trim();
            if (trimmed.isEmpty()) {
                throw ApiException.unprocessable("INVALID_FIRST_NAME", "firstName must not be blank.");
            }
            student.setFirstName(trimmed);
        }
        if (request.middleName() != null) {
            String trimmed = request.middleName().trim();
            student.setMiddleName(trimmed.isEmpty() ? null : trimmed);
        }
        if (request.lastName() != null) {
            String trimmed = request.lastName().trim();
            student.setLastName(trimmed.isEmpty() ? null : trimmed);
        }
        if (request.email() != null) {
            String normEmail = ContactNormalizer.normalizeEmail(request.email());
            if (normEmail != null) {
                studentRepository.findByEmail(normEmail)
                        .filter(existing -> !existing.getId().equals(studentId))
                        .ifPresent(existing -> {
                            throw ApiException.conflict("STUDENT_EMAIL_EXISTS",
                                    "A student with email '" + normEmail + "' already exists.");
                        });
            }
            student.setEmail(normEmail);
        }
        if (request.phoneNumber() != null) {
            String normPhone = ContactNormalizer.normalizePhone(request.phoneNumber());
            if (normPhone != null) {
                studentRepository.findByPhoneNumber(normPhone)
                        .filter(existing -> !existing.getId().equals(studentId))
                        .ifPresent(existing -> {
                            throw ApiException.conflict("STUDENT_PHONE_EXISTS",
                                    "A student with phoneNumber '" + normPhone + "' already exists.");
                        });
            }
            student.setPhoneNumber(normPhone);
        }

        return StudentProfileResponse.from(studentRepository.saveAndFlush(student));
    }
}
