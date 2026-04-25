package com.wcsim.domain;

import com.wcsim.domain.enums.Position;
import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.Period;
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

    /**
     * Stored age — the legacy field. Kept for compatibility with V4/V6 INSERTs
     * that still set it. Reads should prefer {@link #getAge()} which prefers
     * {@link #birthDate} when present.
     */
    @Column(name = "age")
    private Integer age;

    @Column(name = "birth_date")
    private LocalDate birthDate;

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
    public LocalDate getBirthDate() { return birthDate; }

    /**
     * Current age. Computed live from {@link #birthDate} so the value advances
     * as real time passes. Falls back to the stored {@code age} only when the
     * row pre-dates V7 and has no birth date — in practice this should never
     * happen after V7 runs, since it backfills every existing player.
     */
    public int getAge() {
        if (birthDate != null) {
            return Period.between(birthDate, LocalDate.now()).getYears();
        }
        return age != null ? age : 0;
    }

    public Integer getJerseyNumber() { return jerseyNumber; }
    public Map<String, Integer> getAttributes() { return attributes; }
    public String getPhotoUrl() { return photoUrl; }

    public void setTeamId(Long t) { this.teamId = t; }
    public void setName(String n) { this.name = n; }
    public void setPosition(Position p) { this.position = p; }
    public void setSubPosition(String s) { this.subPosition = s; }
    public void setAge(Integer a) { this.age = a; }
    public void setBirthDate(LocalDate d) { this.birthDate = d; }
    public void setJerseyNumber(Integer j) { this.jerseyNumber = j; }
    public void setAttributes(Map<String, Integer> a) { this.attributes = a; }
    public void setPhotoUrl(String p) { this.photoUrl = p; }
}
