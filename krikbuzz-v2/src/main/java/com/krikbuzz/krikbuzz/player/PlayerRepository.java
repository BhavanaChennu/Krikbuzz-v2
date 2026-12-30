package com.krikbuzz.krikbuzz.player;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlayerRepository extends JpaRepository<Player, Long> {
    List<Player> findAllByOrderById();
    List<Player> findByTeamAndPlayingTrueOrderById(String team);
}
