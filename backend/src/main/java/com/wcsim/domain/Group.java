package com.wcsim.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "groups")
public class Group {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 8, unique = true)
    private String name;

    @Column(name = "tournament_id", nullable = false)
    private Long tournamentId;

    protected Group() {}

    public Long getId() { return id; }
    public String getName() { return name; }
    public Long getTournamentId() { return tournamentId; }

    public void setName(String n) { this.name = n; }
    public void setTournamentId(Long t) { this.tournamentId = t; }
}
