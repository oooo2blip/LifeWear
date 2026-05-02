package com.lifewear.service.impl;

import com.lifewear.entity.Category;
import com.lifewear.entity.Item;
import com.lifewear.repository.ItemRepository;
import com.lifewear.service.ItemService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class ItemServiceImpl implements ItemService {
    
    @Autowired
    private ItemRepository itemRepository;
    
    @Override
    public List<Item> getAllItems() {
        return itemRepository.findAllByOrderByUpdatedAtDesc();
    }
    
    @Override
    public List<Item> getItemsByCategory(Category category) {
        return itemRepository.findByCategory(category);
    }
    
    @Override
    public Optional<Item> getItemById(Long id) {
        return itemRepository.findById(id);
    }
    
    @Override
    @Transactional
    public Item createItem(Item item) {
        if (item.getUsageCount() == null) {
            item.setUsageCount(0);
        }
        if (item.getDurability() == null) {
            item.setDurability(100);
        }
        return itemRepository.save(item);
    }
    
    @Override
    @Transactional
    public Item updateItem(Long id, Item itemDetails) {
        return itemRepository.findById(id).map(item -> {
            item.setName(itemDetails.getName());
            item.setCategory(itemDetails.getCategory());
            item.setPurchaseDate(itemDetails.getPurchaseDate());
            item.setNotes(itemDetails.getNotes());
            return itemRepository.save(item);
        }).orElseThrow(() -> new RuntimeException("Item not found with id: " + id));
    }
    
    @Override
    @Transactional
    public void deleteItem(Long id) {
        itemRepository.deleteById(id);
    }
    
    @Override
    @Transactional
    public Item useItem(Long id) {
        return itemRepository.findById(id).map(item -> {
            item.recordUsage();
            return itemRepository.save(item);
        }).orElseThrow(() -> new RuntimeException("Item not found with id: " + id));
    }
    
    @Override
    @Transactional
    public void applyTimeDecayToAllItems() {
        List<Item> items = itemRepository.findAll();
        for (Item item : items) {
            item.applyTimeDecay();
            itemRepository.save(item);
        }
    }
    
    @Override
    public List<Item> getFastAgingItems() {
        List<Item> items = itemRepository.findAll();
        return items.stream()
                .filter(Item::isAgingFast)
                .collect(Collectors.toList());
    }
    
    @Override
    public List<Item> getAlmostWornOutItems() {
        List<Item> items = itemRepository.findAll();
        return items.stream()
                .filter(Item::isAlmostWornOut)
                .collect(Collectors.toList());
    }
}
