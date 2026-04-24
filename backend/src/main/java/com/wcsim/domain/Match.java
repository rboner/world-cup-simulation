package com.wcsim.domain;

import com.wcsim.domain.enums.MatchStage;
import com.wcsim.domain.enums.MatchStatus;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "matches")
public class Match {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private MatchStage stage;

    @Column(name = "home_team_id")
    private Long homeTeamId;

    @Column(name = "away_team_id")
    private Long awayTeamId;

    @Column(name = "home_source", length = 128)
    private String homeSource;

    @Column(name = "away_source", length = 128)
    private String awaySource;

    private Integer matchday;

    @Column(name = "group_id")
    private Long groupId;

    @Column(name = "kickoff_order", nullable = false)
    private int kickoffOrder;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private MatchStatus status;

    @Column(name = "home_score")
    private Integer homeScore;

    @Column(name = "away_score")
    private Integer awayScore;

    @Column(name = "played_at")
    private Instant playedAt;

    public Match() {}

    public Long getId() { return id; }
    public MatchStage getStage() { return stage; }
    public Long getHomeTeamId() { return homeTeamId; }
    public Long getAwayTeamId() { return awayTeamId; }
    public String getHomeSource() { return homeSource; }
    public String getAwaySource() { return awaySource; }
    public Integer getMatchday() { return matchday; }
    public Long getGroupId() { return groupId; }
    public int getKickoffOrder() { return kickoffOrder; }
    public MatchStatus getStatus() { return status; }
    public Integer getHomeScore() { return homeScore; }
    public Integer getAwayScore() { return awayScore; }
    public Instant getPlayedAt() { return playedAt; }

    public void setStage(MatchStage s) { this.stage = s; }
    public void setHomeTeamId(Long h) { this.homeTeamId = h; }
    public void setAwayTeamId(Long a) { this.awayTeamId = a; }
    public void setHomeSource(String s) { this.homeSource = s; }
    public void setAwaySource(String s) { this.awaySource = s; }
    public void setMatchday(Integer m) { this.matchday = m; }
    public void setGroupId(Long g) { this.groupId = g; }
    public void setKickoffOrder(int k) { this.kickoffOrder = k; }
    public void setStatus(MatchStatus s) { this.status = s; }
    public void setHomeScore(Integer h) { this.homeScore = h; }
    public void setAwayScore(Integer a) { this.awayScore = a; }
    public void setPlayedAt(Instant p) { this.playedAt = p; }
}
