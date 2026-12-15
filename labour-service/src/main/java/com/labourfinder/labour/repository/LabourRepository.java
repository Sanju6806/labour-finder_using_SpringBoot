package com.labourfinder.labour.repository;

import com.labourfinder.labour.entity.Labour;
import com.labourfinder.labour.entity.WorkType;
import org.springframework.data.domain.Example;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface LabourRepository extends JpaRepository<Labour, Long>, JpaSpecificationExecutor<Labour> {

    Optional<Labour> findByUserId(Long userId);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByUserId(Long userId);

    /**
     * Coarse bounding-box pre-filter; the exact great-circle distance is applied in the service.
     */
    @Query("""
            select l from Labour l
            where l.latitude between :minLat and :maxLat
              and l.longitude between :minLng and :maxLng
            """)
    List<Labour> findInBoundingBox(@Param("minLat") double minLat, @Param("maxLat") double maxLat,
                                   @Param("minLng") double minLng, @Param("maxLng") double maxLng);

    @Override
    <S extends Labour> List<S> findAll(Example<S> example, Sort sort);

    @Query("""
            select l from Labour l
            where l.latitude between :minLat and :maxLat
              and l.longitude between :minLng and :maxLng
              and l.workType = :workType
            """)
    List<Labour> findInBoundingBoxByWorkType(@Param("minLat") double minLat, @Param("maxLat") double maxLat,
                                             @Param("minLng") double minLng, @Param("maxLng") double maxLng,
                                             @Param("workType") WorkType workType);

    @Query("select l.workType, count(l) from Labour l group by l.workType")
    List<Object[]> countByWorkType();

    @Query("select l.workType, count(l) from Labour l where lower(l.city) = lower(:city) group by l.workType")
    List<Object[]> countByWorkTypeInCity(@Param("city") String city);

    @Query("select distinct l.city from Labour l order by l.city")
    List<String> findDistinctCities();
}
