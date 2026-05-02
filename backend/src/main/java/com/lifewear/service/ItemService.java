package com.lifewear.service;

import com.lifewear.entity.Category;
import com.lifewear.entity.Event;
import com.lifewear.entity.Item;

import java.util.List;
import java.util.Optional;

public interface ItemService {
    
    List<Item> getAllItems();
    
    List<Item> getItemsByCategory(Category category);
    
    Optional<Item> getItemById(Long id);
    
    Item createItem(Item item);
    
    Item updateItem(Long id, Item item);
    
    void deleteItem(Long id);
    
    Item useItem(Long id);
    
    void applyTimeDecayToAllItems();
    
    List<Item> getFastAgingItems();
    
    List<Item> getAlmostWornOutItems();
    
    Item normalRepair(Long id);
    
    Item strongRepair(Long id);
    
    Item maintenance(Long id);
    
    List<Event> getItemEvents(Long id);
    
    List<Event> getRecentItemEvents(Long id);
    
    List<Item> getItemsWithMostNegativeEvents(int limit);
    
    List<Item> getItemsWithMostRepairs(int limit);
    
    void loadRecentEventsForItem(Item item);
    
    void loadRecentEventsForItems(List<Item> items);
}
