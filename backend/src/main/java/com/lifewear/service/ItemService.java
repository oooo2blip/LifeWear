package com.lifewear.service;

import com.lifewear.entity.Category;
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
}
