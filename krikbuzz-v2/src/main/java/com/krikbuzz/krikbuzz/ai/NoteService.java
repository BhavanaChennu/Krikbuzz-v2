package com.krikbuzz.krikbuzz.ai;

import com.krikbuzz.krikbuzz.match.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.web.bind.annotation.*;

// writes a summary after every over and at the end of a match, without anyone asking
@RestController
public class NoteService {
    private final NoteRepository notes;
    private final BallRepository balls;
    private final FixtureRepository fixtures;
    private final GroqClient groq;
    private final Set<String> busy = ConcurrentHashMap.newKeySet();

    public NoteService(NoteRepository notes, BallRepository balls, FixtureRepository fixtures, GroqClient groq) {
        this.notes = notes;
        this.balls = balls;
        this.fixtures = fixtures;
        this.groq = groq;
    }

    @GetMapping("/api/matches/{id}/notes")
    public List<Note> list(@PathVariable String id) {
        return notes.findTop10ByMatchIdOrderByIdDesc(id);
    }

    @Scheduled(fixedDelay = 1000)
    public void watch() {
        for (Fixture f : fixtures.findAll()) {
            var all = balls.findByMatchIdAndSeqGreaterThanOrderBySeq(f.id, 0);
            if (all.isEmpty()) continue;
            int innings = all.get(all.size() - 1).innings;
            var current = all.stream().filter(b -> b.innings == innings).toList();
            var score = Scoreboard.of(current);
            boolean done = Fixture.completed(all);
            int over = score.legalBalls / 6;
            if (!done && (over == 0 || over % 5 != 0)) continue;
            String label = done ? "Result" : "Innings " + innings + ", over " + over;
            String key = f.id + label;
            if (notes.existsByMatchIdAndLabel(f.id, label) || !busy.add(key)) continue;

            var first = Scoreboard.of(all.stream().filter(b -> b.innings == 1).toList());
            String team = innings == 1 ? "India" : f.opponent();
            String facts = team + " " + score.runs + "/" + score.wickets + " after " + score.getOvers() + " overs.";
            if (innings == 2) facts += " Target " + (first.runs + 1) + ".";
            if (done) facts = "India " + first.runs + ". " + f.opponent() + " " + score.runs + ". "
                    + (score.runs > first.runs ? f.opponent() + " won." : score.runs < first.runs ? "India won." : "Match tied.");
            else {
                var last = current.stream().filter(b -> b.overNo == over).toList();
                facts += " Last over: " + last.stream().mapToInt(b -> b.runs + b.extraRuns).sum() + " runs, "
                        + last.stream().filter(b -> b.wicket).count() + " wickets, bowler " + last.get(last.size() - 1).bowler + ".";
            }
            String text = facts;
            // off the scheduler thread, so a slow AI reply never delays the balls
            Thread.ofVirtual().start(() -> write(f.id, label, text, key));
        }
    }

    private void write(String matchId, String label, String facts, String key) {
        Note n = new Note();
        n.matchId = matchId;
        n.label = label;
        n.en = n.hi = n.te = facts;   // used if the AI is unavailable
        try {
            var lines = groq.ask("You are an excited cricket commentator. Using ONLY the facts, reply with exactly "
                    + "3 lines and nothing else: line 1 in English, line 2 the same in Hindi (Devanagari), "
                    + "line 3 the same in Telugu script. One short sentence each, no labels.", facts)
                    .lines().map(String::trim).filter(s -> !s.isEmpty()).toList();
            if (lines.size() == 3 && lines.stream().allMatch(s -> s.length() <= 600)) {
                n.en = lines.get(0);
                n.hi = lines.get(1);
                n.te = lines.get(2);
            }
        } catch (RuntimeException e) {
            System.out.println("AI note failed: " + e.getMessage());
        }
        try { notes.save(n); } finally { busy.remove(key); }
    }
}
