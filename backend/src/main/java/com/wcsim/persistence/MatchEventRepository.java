package com.wcsim.persistence;

import com.wcsim.domain.MatchEvent;
import com.wcsim.domain.enums.EventType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface MatchEventRepository extends JpaRepository<MatchEvent, Long> {

    List<MatchEvent> findByMatchIdOrderByMinuteAsc(Long matchId);

    List<MatchEvent> findByMatchIdAndType(Long matchId, EventType type);

    @Transactional
    void deleteByMatchId(Long matchId);
}
