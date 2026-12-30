package com.krikbuzz.krikbuzz.simulator;

import com.krikbuzz.krikbuzz.match.Ball;
import com.krikbuzz.krikbuzz.match.BallRepository;
import com.krikbuzz.krikbuzz.realtime.MatchHub;
import com.krikbuzz.krikbuzz.match.Scoreboard;
import com.krikbuzz.krikbuzz.ai.CommentaryService;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Random;

@Component
@EnableScheduling
public class Simulator {
    private static final int[] RUNS = {0, 0, 0, 0, 1, 1, 1, 1, 1, 2, 2, 3, 4, 4, 6};

    private final BallRepository repo;
    private final com.krikbuzz.krikbuzz.player.PlayerRepository players;
    private final com.krikbuzz.krikbuzz.match.FixtureRepository fixtures;
    private final MatchHub hub;
    private final CommentaryService commentary;
    private final Random random = new Random();

    public Simulator(BallRepository repo, MatchHub hub, CommentaryService commentary,
                     com.krikbuzz.krikbuzz.player.PlayerRepository players,
                     com.krikbuzz.krikbuzz.match.FixtureRepository fixtures) {
        this.fixtures = fixtures;
        this.players = players;
        this.repo = repo;
        this.hub = hub;
        this.commentary = commentary;
    }

    @Scheduled(fixedRate = 2000)
    public void tick() {
        fixtures.findAll().stream().filter(f -> !f.startTime.isAfter(java.time.Instant.now()))
                .forEach(f -> bowl(f.id));
    }

    public synchronized Ball bowl(String id) {
        if (com.krikbuzz.krikbuzz.match.Fixture.completed(repo.findByMatchIdAndSeqGreaterThanOrderBySeq(id, 0)))
            return null;
        var fixture = fixtures.findById(id).orElse(null);
        if (fixture == null) return null;
        if (fixture.indiaXi == null) {
            var india = players.findByTeamAndPlayingTrueOrderById("India");
            var australia = players.findByTeamAndPlayingTrueOrderById(fixture.opponent());
            if (india.size() != 11 || australia.size() != 11) return null;   // wait for two full XIs
            fixture.indiaXi = names(india);
            fixture.australiaXi = names(australia);
            fixtures.save(fixture);
        }
        Ball last = repo.findTopByMatchIdOrderBySeqDesc(id).orElse(null);
        int innings = last == null ? 1 : last.innings;
        Scoreboard s = Scoreboard.of(repo.findByMatchIdAndInningsOrderBySeq(id, innings));
        if (s.finished()) {
            innings++;
            s = new Scoreboard();
        }

        Ball b = new Ball();
        b.matchId = id;
        b.seq = last == null ? 1 : last.seq + 1;
        b.innings = innings;
        b.overNo = s.legalBalls / 6 + 1;
        b.ball = s.legalBalls % 6 + 1;
        int team = (innings - 1) % 2;
        String[] batting = (team == 0 ? fixture.indiaXi : fixture.australiaXi).split(",");
        String[] fielding = (team == 0 ? fixture.australiaXi : fixture.indiaXi).split(",");
        b.batter = batting[s.striker];
        b.bowler = fielding[10 - (b.overNo - 1) % 5];   // last five in the XI bowl

        int chance = random.nextInt(100);

        b.runs = 0;
        b.extraRuns = 0;
        b.extra = null;
        b.wicket = false;

        if (chance < 4) {
            b.extra = "wide";
            b.extraRuns = 1;
        }
        else if (chance < 6) {
            b.extra = "noball";
            b.extraRuns = 1;
        }
        else if (chance < 11) {
            b.wicket = true;
        }
        else {
            b.runs = RUNS[random.nextInt(RUNS.length)];
        }

        b.commentary = commentary.line(b);
        hub.publish(b);
        return b;
    }

    private String names(java.util.List<com.krikbuzz.krikbuzz.player.Player> xi) {
        // bowlers go last so that they bowl and bat at the tail
        return xi.stream().sorted(java.util.Comparator.comparingInt(p -> "Bowler".equals(p.role) ? 1 : 0))
                .map(p -> p.name).collect(java.util.stream.Collectors.joining(","));
    }
}
