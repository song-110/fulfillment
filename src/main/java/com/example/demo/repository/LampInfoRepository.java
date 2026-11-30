package com.example.demo.repository;

import com.example.demo.entity.LampInfo;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LampInfoRepository extends JpaRepository<LampInfo, String> {
}
