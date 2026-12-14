package com.hutech.matching.repository;

import com.hutech.matching.model.UserMatch;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MatchingRepository extends JpaRepository<UserMatch, Long> {

    List<UserMatch> findAllByOrderByMatchPercentDesc();

    List<UserMatch> findByUser1_IdOrUser2_IdOrderByMatchPercentDesc(Long user1Id, Long user2Id);

    boolean existsByUser1_IdAndUser2_Id(Long user1Id, Long user2Id);

    Optional<UserMatch> findByUser1_IdAndUser2_Id(Long user1Id, Long user2Id);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from UserMatch m where m.user1.id = :id or m.user2.id = :id")
    void deleteInvolving(@Param("id") Long id);

    @Query("select coalesce(avg(m.matchPercent), 0) from UserMatch m")
    double averageMatchPercent();
}
