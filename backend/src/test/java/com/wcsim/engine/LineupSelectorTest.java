package com.wcsim.engine;

import com.wcsim.domain.enums.Position;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;

class LineupSelectorTest {

    @Test
    void picksElevenStartersWithFourFourTwoQuota() {
        List<EnginePlayer> squad = buildSquad();
        Lineup lineup = LineupSelector.select(42L, squad);
        assertThat(lineup.starters()).hasSize(11);
        long gks = lineup.starters().stream().filter(p -> p.position() == Position.GK).count();
        long defs = lineup.starters().stream().filter(p -> p.position() == Position.DEF).count();
        long mids = lineup.starters().stream().filter(p -> p.position() == Position.MID).count();
        long atts = lineup.starters().stream().filter(p -> p.position() == Position.ATT).count();
        assertThat(gks).isEqualTo(1);
        assertThat(defs).isEqualTo(4);
        assertThat(mids).isEqualTo(4);
        assertThat(atts).isEqualTo(2);
    }

    @Test
    void higherRatedPlayerAlwaysStartsAheadOfLowerRatedAtSamePosition() {
        List<EnginePlayer> squad = buildSquad();
        EnginePlayer ringer = striker(100L, "Ringer", 20);
        squad.add(ringer);
        Lineup lineup = LineupSelector.select(1L, squad);
        assertThat(lineup.starters()).contains(ringer);
    }

    @Test
    void benchHoldsExtraPlayersUpToTwelve() {
        List<EnginePlayer> squad = buildSquad();
        assertThat(squad).hasSizeGreaterThanOrEqualTo(23);
        Lineup lineup = LineupSelector.select(1L, squad);
        assertThat(lineup.bench()).hasSizeLessThanOrEqualTo(12);
        assertThat(lineup.starters()).doesNotContainAnyElementsOf(lineup.bench());
    }

    @Test
    void rejectsSquadBelow11() {
        List<EnginePlayer> small = new ArrayList<>();
        for (int i = 0; i < 9; i++) small.add(midfielder((long) i, "P" + i, 12));
        assertThatThrownBy(() -> LineupSelector.select(1L, small))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void sameSquadSameLineup() {
        List<EnginePlayer> squad = buildSquad();
        Lineup a = LineupSelector.select(1L, squad);
        Lineup b = LineupSelector.select(1L, squad);
        assertThat(a.starters()).containsExactlyElementsOf(b.starters());
    }

    private List<EnginePlayer> buildSquad() {
        List<EnginePlayer> s = new ArrayList<>();
        for (int i = 0; i < 3; i++) s.add(gk((long) (10 + i), "GK" + i, 15 - i));
        for (int i = 0; i < 4; i++) s.add(cb((long) (20 + i), "CB" + i, 14 - i));
        for (int i = 0; i < 4; i++) s.add(fb((long) (30 + i), "FB" + i, 13 - i));
        for (int i = 0; i < 3; i++) s.add(midfielder((long) (40 + i), "CM" + i, 14 - i));
        for (int i = 0; i < 3; i++) s.add(am((long) (50 + i), "AM" + i, 13 - i));
        for (int i = 0; i < 2; i++) s.add(dm((long) (60 + i), "DM" + i, 13 - i));
        for (int i = 0; i < 3; i++) s.add(striker((long) (70 + i), "ST" + i, 15 - i));
        for (int i = 0; i < 2; i++) s.add(wg((long) (80 + i), "WG" + i, 14 - i));
        return s;
    }

    private EnginePlayer gk(long id, String n, int l) {
        return new EnginePlayer(id, n, Position.GK, "GK",
                Map.of("handling", l, "reflexes", l, "aerial_ability", l - 1,
                        "positioning", l, "composure", l - 1));
    }
    private EnginePlayer cb(long id, String n, int l) {
        return new EnginePlayer(id, n, Position.DEF, "CB",
                Map.of("tackling", l, "heading", l, "positioning", l, "composure", l - 1,
                        "stamina", l, "aggression", l, "passing", l - 2));
    }
    private EnginePlayer fb(long id, String n, int l) {
        return new EnginePlayer(id, n, Position.DEF, "FB",
                Map.of("pace", l + 1, "tackling", l, "stamina", l, "passing", l,
                        "positioning", l - 1, "heading", l - 2, "aggression", l - 1));
    }
    private EnginePlayer dm(long id, String n, int l) {
        return new EnginePlayer(id, n, Position.MID, "DM",
                Map.of("tackling", l, "passing", l, "positioning", l, "stamina", l,
                        "composure", l - 1, "heading", l - 2, "aggression", l));
    }
    private EnginePlayer midfielder(long id, String n, int l) {
        return new EnginePlayer(id, n, Position.MID, "CM",
                Map.of("passing", l, "stamina", l, "composure", l, "shooting", l - 2,
                        "finishing", l - 3, "tackling", l - 1, "positioning", l, "pace", l - 2));
    }
    private EnginePlayer am(long id, String n, int l) {
        return new EnginePlayer(id, n, Position.MID, "AM",
                Map.of("passing", l, "shooting", l, "finishing", l, "composure", l,
                        "positioning", l, "pace", l, "stamina", l - 2, "heading", l - 3));
    }
    private EnginePlayer wg(long id, String n, int l) {
        return new EnginePlayer(id, n, Position.ATT, "WG",
                Map.of("pace", l + 2, "shooting", l, "finishing", l, "passing", l - 1,
                        "composure", l - 1, "positioning", l, "stamina", l, "heading", l - 3));
    }
    private EnginePlayer striker(long id, String n, int l) {
        return new EnginePlayer(id, n, Position.ATT, "ST",
                Map.of("finishing", l, "shooting", l, "positioning", l, "composure", l - 1,
                        "heading", l, "pace", l, "stamina", l - 2, "aggression", l - 2));
    }
}
