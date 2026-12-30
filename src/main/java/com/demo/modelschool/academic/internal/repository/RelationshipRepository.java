package com.demo.modelschool.academic.internal.repository;

import com.demo.modelschool.academic.internal.entity.*;

import org.springframework.data.jpa.repository.JpaRepository;

public interface RelationshipRepository extends JpaRepository<Relationship, String> {
}
