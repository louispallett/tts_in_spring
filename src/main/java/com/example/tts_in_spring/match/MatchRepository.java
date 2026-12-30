package com.example.tts_in_spring.match;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MatchRepository extends JpaRepository<Match, Long> {
    @EntityGraph(attributePaths = "score")
    List<Match> findByCategory_Tournament_IdOrderById(Long tournamentId);
}
