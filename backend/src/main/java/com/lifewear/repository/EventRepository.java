package com.lifewear.repository;

import com.lifewear.entity.Event;
import com.lifewear.entity.Item;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EventRepository extends JpaRepository<Event, Long> {
    
    List<Event> findByItemOrderByCreatedAtDesc(Item item);
    
    List<Event> findTop3ByItemOrderByCreatedAtDesc(Item item);
    
    List<Event> findByItemAndTypeCategoryOrderByCreatedAtDesc(Item item, String category);
}
