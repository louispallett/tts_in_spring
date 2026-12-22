package com.example.tts_in_spring.player_details;

import com.example.tts_in_spring.tournament.Stage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;

public interface PlayerDetailsRepository extends JpaRepository<PlayerDetails, Long> {
    Optional<PlayerDetails> findByUserIdAndTournamentId(Long userId, Long tournamentId);

    // Both bulk deletes need the users' players and contacts gone first: both reference PlayerDetails.
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from PlayerDetails pd where pd.tournament.id = :tournamentId and pd.user.id in :userIds")
    int deleteAllByTournamentIdAndUserIdIn(@Param("tournamentId") Long tournamentId, @Param("userIds") Collection<Long> userIds);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
        delete from PlayerDetails pd
            where pd.user.id = :userId
                and pd.tournament.id in (select t.id from Tournament t where t.stage in :stages)
    """)
    int deleteAllByUserIdAndTournamentStageIn(@Param("userId") Long userId, @Param("stages") Collection<Stage> stages);
}
