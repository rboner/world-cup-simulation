package com.wcsim.persistence;

import com.wcsim.domain.Match;
import com.wcsim.domain.enums.MatchStage;
import com.wcsim.domain.enums.MatchStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MatchRepository extends JpaRepository<Match, Long> {

    List<Match> findByStage(MatchStage stage);

    List<Match> findByStatus(MatchStatus status);

    List<Match> findByStageAndStatus(MatchStage stage, MatchStatus status);

    List<Match> findByStageAndMatchdayAndStatus(MatchStage stage, Integer matchday, MatchStatus status);

    List<Match> findByGroupId(Long groupId);
}
