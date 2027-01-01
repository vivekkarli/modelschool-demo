package com.demo.modelschool.academic.internal.repository;

import com.demo.modelschool.academic.internal.entity.Subject;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SubjectRepository extends JpaRepository<Subject, Integer> {}
