package com.example.tts_in_spring.tournament_contact;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;

public interface TournamentContactRepository extends JpaRepository<TournamentContact, Long> {
    Optional<TournamentContact> findByPlayerDetailsId(Long playerDetailsId);

    Optional<TournamentContact> findByPlayerDetails_User_IdAndPlayerDetails_Tournament_Id(Long userId, Long tournamentId);

    // The bulk deletes select contacts through their PlayerDetails, which now holds the user and tournament.
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
        delete from TournamentContact tc
            where tc.playerDetails.id in (
                select pd.id from PlayerDetails pd where pd.tournament.id = :tournamentId
            )
    """)
    int deleteAllByTournamentId(@Param("tournamentId") Long tournamentId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
        delete from TournamentContact tc
            where tc.playerDetails.id in (
                select pd.id from PlayerDetails pd where pd.user.id = :userId
            )
    """)
    int deleteAllByUserId(@Param("userId") Long userId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
        delete from TournamentContact tc
            where tc.playerDetails.id in (
                select pd.id from PlayerDetails pd where pd.tournament.id = :tournamentId and pd.user.id in :userIds
            )
    """)
    int deleteAllByTournamentIdAndUserIdIn(@Param("tournamentId") Long tournamentId, @Param("userIds") Collection<Long> userIds);
}
