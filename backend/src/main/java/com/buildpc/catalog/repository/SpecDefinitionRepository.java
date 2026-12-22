package com.buildpc.catalog.repository;

import java.util.Collection;
import java.util.List;

import com.buildpc.catalog.entity.SpecDefinition;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpecDefinitionRepository extends JpaRepository<SpecDefinition, Long> {

    List<SpecDefinition> findByCategoryIdInOrderByPositionAscIdAsc(Collection<Long> categoryIds);

    List<SpecDefinition> findByOptionGroup(String optionGroup);

    boolean existsByCategoryId(long categoryId);
}
