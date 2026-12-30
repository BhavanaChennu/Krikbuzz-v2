package com.krikbuzz.krikbuzz.ai;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NoteRepository extends JpaRepository<Note, Long> {
    List<Note> findTop10ByMatchIdOrderByIdDesc(String matchId);
    boolean existsByMatchIdAndLabel(String matchId, String label);
}
