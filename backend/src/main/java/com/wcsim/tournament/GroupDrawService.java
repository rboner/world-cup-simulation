package com.wcsim.tournament;

import com.wcsim.domain.Group;
import com.wcsim.domain.Team;
import com.wcsim.domain.enums.Confederation;
import com.wcsim.persistence.GroupRepository;
import com.wcsim.persistence.TeamRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

@Service
public class GroupDrawService {

    private final TeamRepository teamRepository;
    private final GroupRepository groupRepository;

    public GroupDrawService(TeamRepository teamRepository, GroupRepository groupRepository) {
        this.teamRepository = teamRepository;
        this.groupRepository = groupRepository;
    }

    @Transactional
    public void draw(long seed) {
        Random rng = new Random(seed);
        List<Team> teams = new ArrayList<>(teamRepository.findAll());
        if (teams.size() != 48) {
            throw new IllegalStateException("Draw requires exactly 48 teams, got " + teams.size());
        }
        teams.sort(Comparator.comparingDouble(Team::getRating).reversed());

        List<Team> pot1 = new ArrayList<>(teams.subList(0, 12));
        List<Team> pot2 = new ArrayList<>(teams.subList(12, 24));
        List<Team> pot3 = new ArrayList<>(teams.subList(24, 36));
        List<Team> pot4 = new ArrayList<>(teams.subList(36, 48));
        Collections.shuffle(pot1, rng);
        Collections.shuffle(pot2, rng);
        Collections.shuffle(pot3, rng);
        Collections.shuffle(pot4, rng);

        List<Group> groups = groupRepository.findAllByOrderByNameAsc();
        if (groups.size() != 12) {
            throw new IllegalStateException("Draw requires 12 groups, got " + groups.size());
        }
        Map<Long, List<Team>> groupTeams = new LinkedHashMap<>();
        for (Group g : groups) groupTeams.put(g.getId(), new ArrayList<>());

        placeInGroups(groups, groupTeams, pot1, rng);
        placeInGroups(groups, groupTeams, pot2, rng);
        placeInGroups(groups, groupTeams, pot3, rng);
        placeInGroups(groups, groupTeams, pot4, rng);

        for (var e : groupTeams.entrySet()) {
            for (Team t : e.getValue()) {
                t.setGroupId(e.getKey());
                teamRepository.save(t);
            }
        }
    }

    private void placeInGroups(List<Group> groups, Map<Long, List<Team>> groupTeams,
                               List<Team> pot, Random rng) {
        List<Team> remaining = new ArrayList<>(pot);
        for (Group g : groups) {
            Team pick = pickNonCollidingOrFallback(remaining, groupTeams.get(g.getId()), rng);
            remaining.remove(pick);
            groupTeams.get(g.getId()).add(pick);
        }
    }

    private Team pickNonCollidingOrFallback(List<Team> pot, List<Team> assignedSoFar, Random rng) {
        EnumSet<Confederation> alreadyInGroup = EnumSet.noneOf(Confederation.class);
        for (Team t : assignedSoFar) alreadyInGroup.add(t.getConfederation());

        List<Team> nonColliding = pot.stream()
                .filter(t -> !alreadyInGroup.contains(t.getConfederation()))
                .toList();
        if (!nonColliding.isEmpty()) {
            return nonColliding.get(rng.nextInt(nonColliding.size()));
        }
        return pot.get(rng.nextInt(pot.size()));
    }
}
