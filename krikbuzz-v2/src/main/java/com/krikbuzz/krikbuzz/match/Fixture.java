package com.krikbuzz.krikbuzz.match;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.List;

@Entity
@Table(name = "matches")
public class Fixture {
    @Id public String id;
    public String venue;
    public Instant startTime;
    public String opponent;
    public String opponent() { return opponent == null ? "Australia" : opponent; }
    public static final List<String> OPPONENTS = List.of("Australia", "Pakistan", "New Zealand", "Sri Lanka", "West Indies");
    // playing XIs, fixed when the match starts
    @Column(length = 800) public String indiaXi;
    @Column(length = 800) public String australiaXi;

    public static boolean completed(List<Ball> balls) {
        var first = Scoreboard.of(balls.stream().filter(b -> b.innings == 1).toList());
        var second = Scoreboard.of(balls.stream().filter(b -> b.innings == 2).toList());
        return second.finished() || (second.legalBalls > 0 && second.runs > first.runs);
    }
}
