package com.example.tts_in_spring.team;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TeamRepository extends JpaRepository<Team, Long> {
    List<Team> findByPlayers_IdOrderById(Long playerId);
}
