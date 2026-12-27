package com.example.carshop.repositories;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.querydsl.QuerydslPredicateExecutor;
import org.springframework.stereotype.Repository;

import com.example.carshop.domain.dto.CarRangesDto;
import com.example.carshop.domain.entity.CarEntity;

@Repository
public interface CarRepository
    extends JpaRepository<CarEntity, Long>, QuerydslPredicateExecutor<CarEntity> {
  List<CarEntity> findByIsPromotedTrueAndIsDraftFalseOrderByIdDesc();

  List<CarEntity> findTop5ByIsDraftFalseOrderByPriceDesc();

  @Query("SELECT new com.example.carshop.domain.dto.CarRangesDto(MIN(c.yearOfProduction), MAX(c.yearOfProduction), MIN(c.mileage), MAX(c.mileage)) FROM CarEntity c WHERE c.isDraft = false")
  CarRangesDto findPublishedRanges();
}
