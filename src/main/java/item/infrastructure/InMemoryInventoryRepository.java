package item.infrastructure;

import item.application.port.InventoryRepository;
import item.domain.inventory.Inventory;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public final class InMemoryInventoryRepository implements InventoryRepository {

    private final ConcurrentMap<UUID, Inventory> inventories = new ConcurrentHashMap<>();

    @Override
    public Inventory getOrCreate(UUID heroId) {
        return inventories.computeIfAbsent(heroId, id -> new Inventory());
    }
}
