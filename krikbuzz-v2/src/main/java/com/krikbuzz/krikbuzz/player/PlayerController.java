package com.krikbuzz.krikbuzz.player;

import com.krikbuzz.krikbuzz.match.BallRepository;
import java.util.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/players")
public class PlayerController implements CommandLineRunner {
    record NewPlayer(String name, String team, String role) {}
    private static final List<String> TEAMS = List.of("India", "Australia", "Pakistan", "New Zealand", "Sri Lanka", "West Indies");
    private static final List<String> ROLES = List.of("Batter", "Bowler", "All-rounder", "Wicketkeeper");
    private final PlayerRepository players;
    private final BallRepository balls;

    public PlayerController(PlayerRepository players, BallRepository balls) {
        this.players = players;
        this.balls = balls;
    }

    @Override
    public void run(String... args) {   // first start only
                seed("India", "Rohit Sharma:Batter,Shubman Gill:Batter,Virat Kohli:Batter,Suryakumar Yadav:Batter,Rishabh Pant:Wicketkeeper,Hardik Pandya:All-rounder,Ravindra Jadeja:All-rounder,Axar Patel:All-rounder,Kuldeep Yadav:Bowler,Arshdeep Singh:Bowler,Jasprit Bumrah:Bowler");
        seed("Australia", "Travis Head:Batter,Mitchell Marsh:All-rounder,Steve Smith:Batter,Glenn Maxwell:All-rounder,Marcus Stoinis:All-rounder,Tim David:Batter,Josh Inglis:Wicketkeeper,Pat Cummins:Bowler,Mitchell Starc:Bowler,Adam Zampa:Bowler,Josh Hazlewood:Bowler");
        seed("Pakistan", "Saim Ayub:Batter,Sahibzada Farhan:Wicketkeeper,Babar Azam:Batter,Fakhar Zaman:Batter,Salman Ali Agha:All-rounder,Mohammad Nawaz:All-rounder,Shadab Khan:All-rounder,Shaheen Afridi:Bowler,Haris Rauf:Bowler,Naseem Shah:Bowler,Abrar Ahmed:Bowler");
        seed("New Zealand", "Finn Allen:Batter,Devon Conway:Wicketkeeper,Rachin Ravindra:All-rounder,Daryl Mitchell:All-rounder,Glenn Phillips:Batter,Mark Chapman:Batter,Mitchell Santner:All-rounder,Matt Henry:Bowler,Lockie Ferguson:Bowler,Ish Sodhi:Bowler,Jacob Duffy:Bowler");
        seed("Sri Lanka", "Pathum Nissanka:Batter,Kusal Mendis:Wicketkeeper,Kusal Perera:Batter,Charith Asalanka:Batter,Kamindu Mendis:All-rounder,Dasun Shanaka:All-rounder,Wanindu Hasaranga:All-rounder,Maheesh Theekshana:Bowler,Matheesha Pathirana:Bowler,Dushmantha Chameera:Bowler,Nuwan Thushara:Bowler");
        seed("West Indies", "Brandon King:Batter,Shai Hope:Wicketkeeper,Shimron Hetmyer:Batter,Rovman Powell:Batter,Sherfane Rutherford:Batter,Romario Shepherd:All-rounder,Jason Holder:All-rounder,Akeal Hosein:Bowler,Gudakesh Motie:Bowler,Alzarri Joseph:Bowler,Shamar Joseph:Bowler");
    }

    private void seed(String team, String list) {
        if (players.findAllByOrderById().stream().anyMatch(p -> p.team.equals(team))) return;
        for (String entry : list.split(",")) {
            Player p = new Player();
            p.name = entry.split(":")[0];
            p.role = entry.split(":")[1];
            p.team = team;
            p.playing = true;
            players.save(p);
        }
    }

    @GetMapping
    public List<Player> all() { return players.findAllByOrderById(); }

    @PostMapping
    public Player add(@RequestBody NewPlayer body, Authentication me) {
        requireAdmin(me);
        String name = body.name() == null ? "" : body.name().trim();
        if (name.isEmpty() || name.length() > 60 || name.contains(",")
                || body.team() == null || !TEAMS.contains(body.team())
                || body.role() == null || !ROLES.contains(body.role()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        if (all().stream().anyMatch(p -> p.name.equalsIgnoreCase(name)))
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        Player p = new Player();
        p.name = name;
        p.team = body.team();
        p.role = body.role();
        return players.save(p);
    }

    @PostMapping("/{id}/toggle")   // move in or out of the playing XI
    public Player toggle(@PathVariable Long id, Authentication me) {
        requireAdmin(me);
        Player p = players.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!p.playing && players.findByTeamAndPlayingTrueOrderById(p.team).size() >= 11)
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        p.playing = !p.playing;
        return players.save(p);
    }

    @GetMapping("/{id}/stats")
    public Map<String, Object> stats(@PathVariable Long id) {
        Player p = players.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        var mine = balls.findAll().stream()
                .filter(b -> p.name.equals(b.batter) || p.name.equals(b.bowler)).toList();
        var bat = mine.stream().filter(b -> p.name.equals(b.batter)).toList();
        var bowl = mine.stream().filter(b -> p.name.equals(b.bowler)).toList();
        int runs = bat.stream().mapToInt(b -> b.runs).sum();
        long faced = bat.stream().filter(b -> !"wide".equals(b.extra)).count();
        var out = new LinkedHashMap<String, Object>();
        out.put("Matches", mine.stream().map(b -> b.matchId).distinct().count());
        out.put("Runs", runs);
        out.put("Balls faced", faced);
        out.put("Strike rate", faced == 0 ? 0 : Math.round(runs * 1000.0 / faced) / 10.0);
        out.put("Fours", bat.stream().filter(b -> b.runs == 4).count());
        out.put("Sixes", bat.stream().filter(b -> b.runs == 6).count());
        out.put("Wickets", bowl.stream().filter(b -> b.wicket).count());
        out.put("Runs conceded", bowl.stream().mapToInt(b -> b.runs + b.extraRuns).sum());
        return out;
    }

    private void requireAdmin(Authentication me) {
        if (me.getAuthorities().stream().noneMatch(a -> a.getAuthority().equals("ROLE_ADMIN")))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }
}
