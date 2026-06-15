package com.example.aviation.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;

@Repository
public interface AirportCacheRepository extends JpaRepository<AirportCacheEntity, String> {

    @Modifying
    @Query("DELETE FROM AirportCacheEntity e WHERE e.fetchedAt < :cutoff")
    void deleteByFetchedAtBefore(@Param("cutoff") Instant cutoff);
}
