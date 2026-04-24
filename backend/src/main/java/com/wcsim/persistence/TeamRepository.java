package com.wcsim.persistence;

import com.wcsim.domain.Team;
import com.wcsim.domain.enums.Confederation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TeamRepository extends JpaRepository<Team, Long> {

    Optional<Team> findByCode(String code);

    List<Team> findByConfederation(Confederation confederation);

    List<Team> findByGroupId(Long groupId);
}
