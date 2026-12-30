package com.krikbuzz.krikbuzz.player;

import jakarta.persistence.*;

@Entity
@Table(name = "players")
public class Player {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    @Column(unique = true, nullable = false)
    public String name;
    public String team;
    public String role;   // Batter, Bowler, All-rounder, Wicketkeeper
    public boolean playing;
}
