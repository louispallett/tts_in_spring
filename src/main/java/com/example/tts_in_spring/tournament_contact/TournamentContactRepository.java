package com.example.tts_in_spring.tournament_contact;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;

public interface TournamentContactRepository extends JpaRepository<TournamentContact, Long> {
    Optional<TournamentContact> findByUserIdAndTournamentId(Long userId, Long tournamentId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from TournamentContact tc where tc.tournament.id = :tournamentId")
    int deleteAllByTournamentId(@Param("tournamentId") Long tournamentId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from TournamentContact tc where tc.user.id = :userId")
    int deleteAllByUserId(@Param("userId") Long userId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from TournamentContact tc where tc.tournament.id = :tournamentId and tc.user.id in :userIds")
    int deleteAllByTournamentIdAndUserIdIn(@Param("tournamentId") Long tournamentId, @Param("userIds") Collection<Long> userIds);
}
