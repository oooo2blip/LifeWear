package com.lifewear.service.impl;

import com.lifewear.entity.Category;
import com.lifewear.entity.Event;
import com.lifewear.entity.Item;
import com.lifewear.repository.EventRepository;
import com.lifewear.repository.ItemRepository;
import com.lifewear.service.ItemService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.stream.Collectors;

@Service
public class ItemServiceImpl implements ItemService {
    
    private static final Random RANDOM = new Random();
    
    @Autowired
    private ItemRepository itemRepository;
    
    @Autowired
    private EventRepository eventRepository;
    
    @Override
    public List<Item> getAllItems() {
        List<Item> items = itemRepository.findAllByOrderByUpdatedAtDesc();
        applyTimeDecayToList(items);
        loadRecentEventsForItems(items);
        return items;
    }
    
    @Override
    public List<Item> getItemsByCategory(Category category) {
        List<Item> items = itemRepository.findByCategory(category);
        applyTimeDecayToList(items);
        loadRecentEventsForItems(items);
        return items;
    }
    
    @Override
    public Optional<Item> getItemById(Long id) {
        Optional<Item> itemOpt = itemRepository.findById(id);
        itemOpt.ifPresent(this::applyTimeDecayToItem);
        itemOpt.ifPresent(this::loadRecentEventsForItem);
        return itemOpt;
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
        if (item.getRepairCount() == null) {
            item.setRepairCount(0);
        }
        if (item.getDecayRateMultiplier() == null) {
            item.setDecayRateMultiplier(1.0);
        }
        if (item.getNegativeEventCount() == null) {
            item.setNegativeEventCount(0);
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
            applyTimeDecayToItem(item);
            
            item.recordUsage();
            createEvent(item, Event.EventType.USE, "使用物品", -item.getRecentChange());
            
            if (Item.shouldTriggerEventOnUse()) {
                triggerRandomEvent(item);
            }
            
            Item savedItem = itemRepository.save(item);
            loadRecentEventsForItem(savedItem);
            return savedItem;
        }).orElseThrow(() -> new RuntimeException("Item not found with id: " + id));
    }
    
    @Override
    @Transactional
    public void applyTimeDecayToAllItems() {
        List<Item> items = itemRepository.findAll();
        for (Item item : items) {
            boolean hasDecayChange = item.applyTimeDecay();
            
            if (hasDecayChange) {
                if (Item.shouldTriggerEventOnDecay()) {
                    triggerRandomEvent(item);
                }
                itemRepository.save(item);
            }
        }
    }
    
    private void applyTimeDecayToList(List<Item> items) {
        for (Item item : items) {
            applyTimeDecayToItem(item);
        }
    }
    
    @Transactional
    public void applyTimeDecayToItem(Item item) {
        if (item == null) {
            return;
        }
        
        boolean hasDecayChange = item.applyTimeDecay();
        
        if (hasDecayChange) {
            if (Item.shouldTriggerEventOnDecay()) {
                triggerRandomEvent(item);
            }
            itemRepository.save(item);
        }
    }
    
    @Override
    public List<Item> getFastAgingItems() {
        List<Item> items = itemRepository.findAll();
        applyTimeDecayToList(items);
        List<Item> result = items.stream()
                .filter(Item::isAgingFast)
                .collect(Collectors.toList());
        loadRecentEventsForItems(result);
        return result;
    }
    
    @Override
    public List<Item> getAlmostWornOutItems() {
        List<Item> items = itemRepository.findAll();
        applyTimeDecayToList(items);
        List<Item> result = items.stream()
                .filter(Item::isAlmostWornOut)
                .collect(Collectors.toList());
        loadRecentEventsForItems(result);
        return result;
    }
    
    @Override
    @Transactional
    public Item normalRepair(Long id) {
        return itemRepository.findById(id).map(item -> {
            applyTimeDecayToItem(item);
            
            item.applyNormalRepair();
            createEvent(item, Event.EventType.NORMAL_REPAIR, "普通修复: +" + item.getRecentChange(), item.getRecentChange());
            
            Item savedItem = itemRepository.save(item);
            loadRecentEventsForItem(savedItem);
            return savedItem;
        }).orElseThrow(() -> new RuntimeException("Item not found with id: " + id));
    }
    
    @Override
    @Transactional
    public Item strongRepair(Long id) {
        return itemRepository.findById(id).map(item -> {
            applyTimeDecayToItem(item);
            
            boolean success = item.applyStrongRepair();
            
            if (success) {
                createEvent(item, Event.EventType.STRONG_REPAIR, "强力修复成功: +" + item.getRecentChange(), item.getRecentChange());
            } else {
                createEvent(item, Event.EventType.REPAIR_FAILED, "强力修复失败", 0);
            }
            
            Item savedItem = itemRepository.save(item);
            loadRecentEventsForItem(savedItem);
            return savedItem;
        }).orElseThrow(() -> new RuntimeException("Item not found with id: " + id));
    }
    
    @Override
    @Transactional
    public Item maintenance(Long id) {
        return itemRepository.findById(id).map(item -> {
            applyTimeDecayToItem(item);
            
            item.applyMaintenance();
            createEvent(item, Event.EventType.MAINTENANCE, "维护完成，衰减速度降低", 0);
            
            Item savedItem = itemRepository.save(item);
            loadRecentEventsForItem(savedItem);
            return savedItem;
        }).orElseThrow(() -> new RuntimeException("Item not found with id: " + id));
    }
    
    @Override
    public List<Event> getItemEvents(Long id) {
        return itemRepository.findById(id)
                .map(item -> eventRepository.findByItemOrderByCreatedAtDesc(item))
                .orElseThrow(() -> new RuntimeException("Item not found with id: " + id));
    }
    
    @Override
    public List<Event> getRecentItemEvents(Long id) {
        return itemRepository.findById(id)
                .map(item -> eventRepository.findTop3ByItemOrderByCreatedAtDesc(item))
                .orElseThrow(() -> new RuntimeException("Item not found with id: " + id));
    }
    
    @Override
    public List<Item> getItemsWithMostNegativeEvents(int limit) {
        List<Item> items = itemRepository.findAll();
        applyTimeDecayToList(items);
        List<Item> result = items.stream()
                .filter(item -> item.getNegativeEventCount() != null && item.getNegativeEventCount() > 0)
                .sorted(Comparator.comparing(Item::getNegativeEventCount, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(limit)
                .collect(Collectors.toList());
        loadRecentEventsForItems(result);
        return result;
    }
    
    @Override
    public List<Item> getItemsWithMostRepairs(int limit) {
        List<Item> items = itemRepository.findAll();
        applyTimeDecayToList(items);
        List<Item> result = items.stream()
                .filter(item -> item.getRepairCount() != null && item.getRepairCount() > 0)
                .sorted(Comparator.comparing(Item::getRepairCount, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(limit)
                .collect(Collectors.toList());
        loadRecentEventsForItems(result);
        return result;
    }
    
    @Override
    public void loadRecentEventsForItem(Item item) {
        if (item != null && item.getId() != null) {
            List<Event> recentEvents = eventRepository.findTop3ByItemOrderByCreatedAtDesc(item);
            item.setRecentEvents(recentEvents);
        }
    }
    
    @Override
    public void loadRecentEventsForItems(List<Item> items) {
        if (items != null) {
            for (Item item : items) {
                loadRecentEventsForItem(item);
            }
        }
    }
    
    private void triggerRandomEvent(Item item) {
        int eventType = RANDOM.nextInt(4);
        switch (eventType) {
            case 0:
                triggerSlightDamage(item);
                break;
            case 1:
                triggerSevereDamage(item);
                break;
            case 2:
                triggerStatusPollution(item);
                break;
            case 3:
                triggerShortTermStability(item);
                break;
        }
    }
    
    private void triggerSlightDamage(Item item) {
        int damage = Item.getRandomSlightDamage();
        int oldDurability = item.getDurability();
        item.setDurability(Math.max(0, item.getDurability() + damage));
        item.setRecentChange(item.getDurability() - oldDurability);
        item.addNegativeEvent();
        createEvent(item, Event.EventType.SLIGHT_DAMAGE, "轻微损坏: " + damage, damage);
    }
    
    private void triggerSevereDamage(Item item) {
        int damage = Item.getRandomSevereDamage();
        int oldDurability = item.getDurability();
        item.setDurability(Math.max(0, item.getDurability() + damage));
        item.setRecentChange(item.getDurability() - oldDurability);
        item.addNegativeEvent();
        createEvent(item, Event.EventType.SEVERE_DAMAGE, "严重损坏: " + damage, damage);
    }
    
    private void triggerStatusPollution(Item item) {
        item.applyStatusPollution();
        item.addNegativeEvent();
        createEvent(item, Event.EventType.STATUS_POLLUTION, "状态污染: 衰减速度增加", 0);
    }
    
    private void triggerShortTermStability(Item item) {
        item.applyShortTermStability();
        createEvent(item, Event.EventType.SHORT_TERM_STABLE, "短期稳定: 暂停衰减24小时", 0);
    }
    
    private void createEvent(Item item, Event.EventType type, String description, Integer durabilityChange) {
        Event event = new Event();
        event.setItem(item);
        event.setType(type);
        event.setDescription(description);
        event.setDurabilityChange(durabilityChange);
        eventRepository.save(event);
    }
}
