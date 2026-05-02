package com.lifewear.repository;

import com.lifewear.entity.Category;
import com.lifewear.entity.Item;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ItemRepository extends JpaRepository<Item, Long> {
    
    List<Item> findByCategory(Category category);
    
    List<Item> findAllByOrderByUpdatedAtDesc();
}
