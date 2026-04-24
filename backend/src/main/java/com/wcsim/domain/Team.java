package com.wcsim.domain;

import com.wcsim.domain.enums.Confederation;
import jakarta.persistence.*;

@Entity
@Table(name = "team")
public class Team {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true, length = 8)
    private String code;

    @Column(name = "flag_emoji", length = 16)
    private String flagEmoji;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private Confederation confederation;

    @Column(name = "group_id")
    private Long groupId;

    private Double rating;

    protected Team() {}

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getCode() { return code; }
    public String getFlagEmoji() { return flagEmoji; }
    public Confederation getConfederation() { return confederation; }
    public Long getGroupId() { return groupId; }
    public Double getRating() { return rating; }

    public void setName(String name) { this.name = name; }
    public void setCode(String code) { this.code = code; }
    public void setFlagEmoji(String s) { this.flagEmoji = s; }
    public void setConfederation(Confederation c) { this.confederation = c; }
    public void setGroupId(Long g) { this.groupId = g; }
    public void setRating(Double r) { this.rating = r; }
}
