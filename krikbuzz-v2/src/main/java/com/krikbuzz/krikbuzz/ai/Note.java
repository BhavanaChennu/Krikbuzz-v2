package com.krikbuzz.krikbuzz.ai;

import jakarta.persistence.*;

@Entity
@Table(name = "ai_notes", uniqueConstraints = @UniqueConstraint(columnNames = {"match_id", "label"}))
public class Note {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public String matchId;
    public String label;
    @Column(length = 600) public String en;
    @Column(length = 600) public String hi;
    @Column(length = 600) public String te;
}
