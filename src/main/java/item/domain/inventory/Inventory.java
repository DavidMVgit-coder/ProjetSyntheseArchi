package item.domain.inventory;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import item.domain.exception.InventoryFullException;

public class Inventory {
    private static final int MAX_CAPACITY = 10;
    private final List<InventoryItem> items = new ArrayList<>();

    public synchronized void addItem(InventoryItem item) {
        Objects.requireNonNull(item, "L'objet est requis.");
        if (items.size() >= MAX_CAPACITY) {
            throw new InventoryFullException(MAX_CAPACITY);
        }
        items.add(item);
    }

    public synchronized boolean removeItem(InventoryItem item) {
        return items.remove(item);
    }

    public synchronized boolean contains(InventoryItem item) {
        return items.contains(item);
    }

    public synchronized List<InventoryItem> getItems() {
        return List.copyOf(items);
    }
}
