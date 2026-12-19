package br.com.panelward.modules.targets.repository;

import br.com.panelward.modules.targets.entity.Target;
import br.com.panelward.modules.targets.entity.TargetType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;


public interface TargetRepository extends JpaRepository<Target, UUID> {

    // List<Target> findAllByYearOrderByIndicatorTypeAsc(int year);
    @Query(
        value = """
            SElECT *
            FROM Target t
            WHERE t.year = :year
            ORDER BY t.indicator_type ASC
        """,
        nativeQuery = true
    )
    List<Target> findAllByYearOrderByIndicatorTypeAsc(
        @Param("year") int year
    );

    
    // Optional<Target> findByIndicatorTypeAndYear(TargetType indicatorType, int year);
    @Query("""
        SELECT t
        FROM Target t
        WHERE t.indicatorType = :indicatorType
            AND t.year = :year
        """)
    Optional<Target> findByIndicatorTypeAndYear(
        @Param("indicatorType") TargetType indicatorType,
        @Param("year") int year
    );

}
