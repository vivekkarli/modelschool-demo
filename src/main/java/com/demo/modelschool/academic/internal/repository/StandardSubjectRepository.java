package com.demo.modelschool.academic.internal.repository;

import com.demo.modelschool.academic.internal.entity.StandardSubject;
import com.demo.modelschool.academic.internal.entity.StandardSubjectId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StandardSubjectRepository extends JpaRepository<StandardSubject, StandardSubjectId> {}
