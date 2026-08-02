package com.jichi.voiceshopping.repository;

import com.jichi.voiceshopping.entity.ProductEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductRepository extends JpaRepository<ProductEntity, Long> {

    List<ProductEntity> findByStatus(String status);

    List<ProductEntity> findByIdIn(List<Long> ids);
}