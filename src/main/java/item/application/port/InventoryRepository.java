package item.application.port;

import item.domain.inventory.Inventory;

import java.util.UUID;

public interface InventoryRepository {

    Inventory getOrCreate(UUID heroId);
}
