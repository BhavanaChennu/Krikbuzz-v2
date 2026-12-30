package com.krikbuzz.krikbuzz.match;

import java.time.Instant;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/matches")
public class MatchController {
    record NewMatch(String venue, Instant startTime, String opponent) {}
    private final BallRepository repo;
    private final FixtureRepository fixtures;

    public MatchController(BallRepository repo, FixtureRepository fixtures) {
        this.repo = repo;
        this.fixtures = fixtures;
    }

    @GetMapping
    public List<Map<String, Object>> matches() {
        return fixtures.findAll().stream().sorted(Comparator.comparing(f -> f.startTime)).map(f -> {
            var balls = repo.findByMatchIdAndSeqGreaterThanOrderBySeq(f.id, 0);
            var a = Scoreboard.of(balls.stream().filter(b -> b.innings == 1).toList());
            var b = Scoreboard.of(balls.stream().filter(x -> x.innings == 2).toList());
            String status = Fixture.completed(balls) ? "completed"
                    : f.startTime.isAfter(Instant.now()) ? "upcoming" : "live";
            String result = !status.equals("completed") ? ""
                    : b.runs > a.runs ? f.opponent() + " won by " + (10 - b.wickets) + " wickets"
                    : b.runs < a.runs ? "India won by " + (a.runs - b.runs) + " runs" : "Match tied";
            return Map.<String, Object>of("id", f.id, "venue", f.venue, "startTime", f.startTime,
                    "status", status, "result", result, "opponent", f.opponent(),
                    "india", a.runs + "/" + a.wickets + " (" + a.getOvers() + ")",
                    "australia", b.runs + "/" + b.wickets + " (" + b.getOvers() + ")");
        }).toList();
    }

    @PostMapping   // admin only, see SecurityConfig
    public Fixture create(@RequestBody NewMatch body) {
        if (body.venue() == null || body.venue().isBlank() || body.startTime() == null
                || body.startTime().isBefore(Instant.now())
                || body.opponent() == null || !Fixture.OPPONENTS.contains(body.opponent()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        Fixture f = new Fixture();
        f.id = UUID.randomUUID().toString();
        f.venue = body.venue().trim();
        f.startTime = body.startTime();
        f.opponent = body.opponent();
        return fixtures.save(f);
    }

    @GetMapping("/{id}/balls")
    public Map<String, List<Ball>> balls(@PathVariable String id,
                                         @RequestParam(defaultValue = "0") long since) {
        return Map.of("balls", repo.findByMatchIdAndSeqGreaterThanOrderBySeq(id, since));
    }
}
