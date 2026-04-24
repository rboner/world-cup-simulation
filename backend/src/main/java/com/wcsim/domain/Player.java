package com.wcsim.domain;

import com.wcsim.domain.enums.Position;
import jakarta.persistence.*;

import java.util.HashMap;
import java.util.Map;

@Entity
@Table(name = "player")
public class Player {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "team_id", nullable = false)
    private Long teamId;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Position position;

    @Column(name = "sub_position", length = 16)
    private String subPosition;

    @Column(nullable = false)
    private int age;

    @Column(name = "jersey_number")
    private Integer jerseyNumber;

    @Convert(converter = PlayerAttributesConverter.class)
    @Column(nullable = false, columnDefinition = "CLOB")
    private Map<String, Integer> attributes = new HashMap<>();

    @Column(name = "photo_url", length = 512)
    private String photoUrl;

    public Player() {}

    public Long getId() { return id; }
    public Long getTeamId() { return teamId; }
    public String getName() { return name; }
    public Position getPosition() { return position; }
    public String getSubPosition() { return subPosition; }
    public int getAge() { return age; }
    public Integer getJerseyNumber() { return jerseyNumber; }
    public Map<String, Integer> getAttributes() { return attributes; }
    public String getPhotoUrl() { return photoUrl; }

    public void setTeamId(Long t) { this.teamId = t; }
    public void setName(String n) { this.name = n; }
    public void setPosition(Position p) { this.position = p; }
    public void setSubPosition(String s) { this.subPosition = s; }
    public void setAge(int a) { this.age = a; }
    public void setJerseyNumber(Integer j) { this.jerseyNumber = j; }
    public void setAttributes(Map<String, Integer> a) { this.attributes = a; }
    public void setPhotoUrl(String p) { this.photoUrl = p; }
}
