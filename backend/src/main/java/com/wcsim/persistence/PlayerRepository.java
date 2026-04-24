package com.wcsim.persistence;

import com.wcsim.domain.Player;
import com.wcsim.domain.enums.Position;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PlayerRepository extends JpaRepository<Player, Long> {

    List<Player> findByTeamId(Long teamId);

    List<Player> findByTeamIdAndPosition(Long teamId, Position position);
}
