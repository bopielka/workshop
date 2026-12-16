package com.example.carshop.repositories;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.example.carshop.domain.entity.CarImageEntity;

@Repository
public interface CarImageRepository extends JpaRepository<CarImageEntity, Long> {

  @Query("SELECT new com.example.carshop.repositories.CarImageMetadata(i.id, i.car.id, i.filename, i.contentType, i.size, i.isMain) FROM CarImageEntity i WHERE i.car.id IN :carIds ORDER BY i.id")
  List<CarImageMetadata> findMetadataByCarIds(@Param("carIds") Collection<Long> carIds);

  @Query("SELECT i.id FROM CarImageEntity i WHERE i.car.id = :carId")
  List<Long> findIdsByCarId(@Param("carId") Long carId);

  @Modifying
  @Query("UPDATE CarImageEntity img SET img.isMain = false WHERE img.car.id = :carId")
  void clearMainForCar(@Param("carId") Long carId);

  @Modifying
  @Query("UPDATE CarImageEntity img SET img.isMain = true WHERE img.id = :imageId")
  void setAsMain(@Param("imageId") Long imageId);
}
