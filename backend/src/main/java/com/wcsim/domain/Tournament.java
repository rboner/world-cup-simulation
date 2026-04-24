package com.wcsim.domain;

import com.wcsim.domain.enums.TournamentStage;
import jakarta.persistence.*;

@Entity
@Table(name = "tournament")
public class Tournament {

    @Id
    private Long id;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private TournamentStage stage;

    @Column(name = "champion_team_id")
    private Long championTeamId;

    @Column(name = "tournament_version", nullable = false)
    private int tournamentVersion = 1;

    protected Tournament() {}

    public Tournament(Long id, String name, TournamentStage stage, int tournamentVersion) {
        this.id = id;
        this.name = name;
        this.stage = stage;
        this.tournamentVersion = tournamentVersion;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public TournamentStage getStage() { return stage; }
    public Long getChampionTeamId() { return championTeamId; }
    public int getTournamentVersion() { return tournamentVersion; }

    public void setName(String name) { this.name = name; }
    public void setStage(TournamentStage stage) { this.stage = stage; }
    public void setChampionTeamId(Long championTeamId) { this.championTeamId = championTeamId; }
    public void setTournamentVersion(int v) { this.tournamentVersion = v; }
}
