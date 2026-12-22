package com.example.tts_in_spring.player;

import com.example.tts_in_spring.tournament.Stage;
import com.example.tts_in_spring.tournament.Tournament;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PlayerRepository extends JpaRepository<Player, Long> {
    Optional<Player> findByPlayerDetails_User_IdAndCategoryId(Long userId, Long categoryId);
    boolean existsByPlayerDetails_User_IdAndPlayerDetails_Tournament_Id(Long userId, Long tournamentId);
    boolean existsByPlayerDetails_User_IdAndPlayerDetails_Tournament_IdAndCategoryIdNot(Long userId, Long tournamentId, Long categoryId);
    List<Player> findByPlayerDetails_User_IdAndPlayerDetails_Tournament_Id(Long userId, Long tournamentId);
    List<Player> findByPlayerDetails_User_IdAndPlayerDetails_Tournament_Stage(Long userId, Stage stage);
    @Query("""
        select distinct t
            from Player p
                join p.playerDetails pd
                    join pd.tournament t
                        where pd.user.id = :userId
    """)
    List<Tournament> findPlayingTournaments(@Param("userId") Long userId);
}
