package com.lifewear.controller;

import com.lifewear.entity.Category;
import com.lifewear.entity.Item;
import com.lifewear.service.ItemService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/items")
public class ItemController {
    
    @Autowired
    private ItemService itemService;
    
    @GetMapping
    public List<Item> getAllItems(@RequestParam(required = false) Category category,
                                    @RequestParam(required = false) String filter) {
        if (filter != null) {
            switch (filter) {
                case "fast-aging":
                    return itemService.getFastAgingItems();
                case "almost-worn-out":
                    return itemService.getAlmostWornOutItems();
            }
        }
        
        if (category != null) {
            return itemService.getItemsByCategory(category);
        }
        return itemService.getAllItems();
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<Item> getItemById(@PathVariable Long id) {
        return itemService.getItemById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
    
    @PostMapping
    public ResponseEntity<Item> createItem(@RequestBody Item item) {
        Item createdItem = itemService.createItem(item);
        return ResponseEntity.status(HttpStatus.CREATED).body(createdItem);
    }
    
    @PutMapping("/{id}")
    public ResponseEntity<Item> updateItem(@PathVariable Long id, @RequestBody Item itemDetails) {
        try {
            Item updatedItem = itemService.updateItem(id, itemDetails);
            return ResponseEntity.ok(updatedItem);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }
    
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Boolean>> deleteItem(@PathVariable Long id) {
        try {
            itemService.deleteItem(id);
            Map<String, Boolean> response = new HashMap<>();
            response.put("deleted", true);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }
    
    @PostMapping("/{id}/use")
    public ResponseEntity<Item> useItem(@PathVariable Long id) {
        try {
            Item updatedItem = itemService.useItem(id);
            return ResponseEntity.ok(updatedItem);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }
    
    @GetMapping("/categories")
    public ResponseEntity<List<Map<String, Object>>> getCategories() {
        List<Map<String, Object>> categories = new java.util.ArrayList<>();
        for (Category category : Category.values()) {
            Map<String, Object> map = new java.util.HashMap<>();
            map.put("value", category.name());
            map.put("label", category.getDisplayName());
            categories.add(map);
        }
        return ResponseEntity.ok(categories);
    }
    
    @GetMapping("/statuses")
    public ResponseEntity<List<Map<String, Object>>> getStatuses() {
        List<Map<String, Object>> statuses = new java.util.ArrayList<>();
        for (Item.Status status : Item.Status.values()) {
            Map<String, Object> map = new java.util.HashMap<>();
            map.put("value", status.name());
            map.put("label", status.getDisplayName());
            map.put("color", status.getColor());
            statuses.add(map);
        }
        return ResponseEntity.ok(statuses);
    }
}
