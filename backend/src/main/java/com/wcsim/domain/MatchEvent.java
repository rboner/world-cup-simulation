package com.wcsim.domain;

import com.wcsim.domain.enums.EventType;
import jakarta.persistence.*;

@Entity
@Table(name = "match_event")
public class MatchEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "match_id", nullable = false)
    private Long matchId;

    @Column(name = "match_minute", nullable = false)
    private int minute;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private EventType type;

    @Column(name = "primary_player_id")
    private Long primaryPlayerId;

    @Column(name = "secondary_player_id")
    private Long secondaryPlayerId;

    @Column(name = "team_id", nullable = false)
    private Long teamId;

    @Column(length = 512)
    private String description;

    public MatchEvent() {}

    public Long getId() { return id; }
    public Long getMatchId() { return matchId; }
    public int getMinute() { return minute; }
    public EventType getType() { return type; }
    public Long getPrimaryPlayerId() { return primaryPlayerId; }
    public Long getSecondaryPlayerId() { return secondaryPlayerId; }
    public Long getTeamId() { return teamId; }
    public String getDescription() { return description; }

    public void setMatchId(Long m) { this.matchId = m; }
    public void setMinute(int m) { this.minute = m; }
    public void setType(EventType t) { this.type = t; }
    public void setPrimaryPlayerId(Long p) { this.primaryPlayerId = p; }
    public void setSecondaryPlayerId(Long s) { this.secondaryPlayerId = s; }
    public void setTeamId(Long t) { this.teamId = t; }
    public void setDescription(String d) { this.description = d; }
}
