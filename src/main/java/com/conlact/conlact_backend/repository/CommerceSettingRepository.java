package com.conlact.conlact_backend.repository;

import com.conlact.conlact_backend.entity.CommerceSetting;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CommerceSettingRepository extends JpaRepository<CommerceSetting, String> {
}
