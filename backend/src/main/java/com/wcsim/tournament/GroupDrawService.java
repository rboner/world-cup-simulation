package com.wcsim.tournament;

import com.wcsim.domain.Group;
import com.wcsim.domain.Team;
import com.wcsim.persistence.GroupRepository;
import com.wcsim.persistence.TeamRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * Pins teams to the real FIFA World Cup 2026 group draw (5 Dec 2025) plus the
 * playoff winners (31 Mar 2026). After V5 migration the seed contains the actual
 * 48 qualified teams, so every slot here resolves to its real-life occupant.
 * The seed parameter is preserved for the caller's interface but ignored.
 */
@Service
public class GroupDrawService {

    private final TeamRepository teamRepository;
    private final GroupRepository groupRepository;

    private static final Map<String, List<String>> REAL_GROUPS = Map.ofEntries(
            Map.entry("A", List.of("MEX", "RSA", "KOR", "CZE")),
            Map.entry("B", List.of("CAN", "BIH", "QAT", "SUI")),
            Map.entry("C", List.of("BRA", "MAR", "HAI", "SCO")),
            Map.entry("D", List.of("USA", "PAR", "AUS", "TUR")),
            Map.entry("E", List.of("GER", "CUW", "CIV", "ECU")),
            Map.entry("F", List.of("NED", "JPN", "SWE", "TUN")),
            Map.entry("G", List.of("BEL", "EGY", "IRN", "NZL")),
            Map.entry("H", List.of("ESP", "CPV", "KSA", "URU")),
            Map.entry("I", List.of("FRA", "SEN", "IRQ", "NOR")),
            Map.entry("J", List.of("ARG", "ALG", "AUT", "JOR")),
            Map.entry("K", List.of("POR", "COD", "UZB", "COL")),
            Map.entry("L", List.of("ENG", "CRO", "GHA", "PAN"))
    );

    public GroupDrawService(TeamRepository teamRepository, GroupRepository groupRepository) {
        this.teamRepository = teamRepository;
        this.groupRepository = groupRepository;
    }

    @Transactional
    public void draw(long seed) {
        List<Team> teams = teamRepository.findAll();
        if (teams.size() != 48) {
            throw new IllegalStateException("Draw requires exactly 48 teams, got " + teams.size());
        }
        List<Group> groups = groupRepository.findAllByOrderByNameAsc();
        if (groups.size() != 12) {
            throw new IllegalStateException("Draw requires 12 groups, got " + groups.size());
        }

        Map<String, Team> teamsByCode = teams.stream()
                .collect(java.util.stream.Collectors.toMap(Team::getCode, t -> t));

        for (Group g : groups) {
            List<String> codes = REAL_GROUPS.get(g.getName());
            if (codes == null) {
                throw new IllegalStateException("No mapping for group " + g.getName());
            }
            for (String code : codes) {
                Team t = teamsByCode.get(code);
                if (t == null) {
                    throw new IllegalStateException(
                            "Team code " + code + " (group " + g.getName() + ") not in seed");
                }
                t.setGroupId(g.getId());
                teamRepository.save(t);
            }
        }
    }
}
