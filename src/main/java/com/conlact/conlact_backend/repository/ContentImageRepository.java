package com.conlact.conlact_backend.repository;

import com.conlact.conlact_backend.entity.ContentImage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ContentImageRepository extends JpaRepository<ContentImage, String> {
}
