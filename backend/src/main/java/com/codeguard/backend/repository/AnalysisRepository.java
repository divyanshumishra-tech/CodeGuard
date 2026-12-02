
package com.codeguard.backend.repository;

import com.codeguard.backend.entity.Analysis;
import com.codeguard.backend.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;





import java.util.Optional;

public interface AnalysisRepository extends JpaRepository<Analysis, Long> {

    Page<Analysis> findAllByUser(
            User user,
            Pageable pageable
    );

    Optional<Analysis> findByIdAndUser(
            Long id,
            User user
    );
    
long countByUser_Id(Long userId);

long countByUser_IdAndStatus(Long userId, String status);

@Query(value = """
    SELECT COALESCE(
        SUM(jsonb_array_length(COALESCE(a.findings, '[]'::jsonb))),
        0
    )
    FROM analyses a
    WHERE a.user_id = :userId
    """, nativeQuery = true)
Long countFindingObjectsByUserId(@Param("userId") Long userId);

@Query(value = """
    SELECT f->>'severity' AS severity, COUNT(*) AS total
    FROM analyses a
    CROSS JOIN LATERAL
        jsonb_array_elements(
            COALESCE(a.findings, '[]'::jsonb)
        ) AS f
    WHERE a.user_id = :userId
    GROUP BY f->>'severity'
    """, nativeQuery = true)
List<Object[]> countFindingsBySeverityForUser(
        @Param("userId") Long userId
);



}
