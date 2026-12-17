package com.example.tts_in_spring.tournament;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TournamentRepository extends JpaRepository<Tournament, Long> {
    Optional<Tournament> findByCode(String code);
    boolean existsByCode(String code);

    List<Tournament> findByHostIdAndStageNot(Long hostId, Stage stage);

    List<Tournament> findByHostIdOrderByDateCreatedDesc(Long hostId);
}
