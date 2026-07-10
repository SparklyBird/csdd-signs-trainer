package com.example.signs.repo;

import com.example.signs.model.RoadSign;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RoadSignRepository extends JpaRepository<RoadSign, Long> {
    List<RoadSign> findByCodeIn(List<String> codes);
}
