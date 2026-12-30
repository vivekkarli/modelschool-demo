package com.demo.modelschool.student.internal.service;

import com.demo.modelschool.student.internal.entity.*;
import com.demo.modelschool.student.internal.repository.*;
import com.demo.modelschool.student.internal.dto.*;
import com.demo.modelschool.student.internal.service.*;

import com.demo.modelschool.common.ApiException;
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

        return StudentProfileResponse.from(studentRepository.saveAndFlush(student));
    }
}
