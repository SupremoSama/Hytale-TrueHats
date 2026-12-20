package com.supremosan.truehats;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.EntityEventSystem;
import com.hypixel.hytale.server.core.event.events.ecs.InventoryChangeEvent;
import com.hypixel.hytale.server.core.event.events.player.PlayerReadyEvent;
import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.supremosan.custominventory.api.EquipmentManager;
import com.supremosan.custominventory.api.ExtraEquipment;
import com.supremosan.custominventory.api.InventoryRegistry;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Fills CustomInventory's hat slot: which items it takes, what wearing one does, and hats saved by older versions. */
public final class HatEquipment {
    private static final List<InventoryRegistry.Registration> REGISTRATIONS = new CopyOnWriteArrayList<>();
    /** Where TrueBackpack kept the worn hat before CustomInventory had a hat slot. */
    private static final short LEGACY_STORAGE_SLOT = 1;

    private HatEquipment() {
    }

    public static void register(TrueHats plugin) {
        ExtraEquipment.registerItems(ExtraEquipment.HAT, item -> HatRegistry.isHat(item.getItemId()));
        REGISTRATIONS.add(EquipmentManager.addListener(ExtraEquipment.HAT, HatArmorListener.INSTANCE));
        plugin.getEntityStoreRegistry().registerSystem(new ClearUnequippedFlags());
        plugin.getEventRegistry().registerGlobal(PlayerReadyEvent.class, event -> {
            var ref = event.getPlayerRef();
            var store = ref.getStore();
            store.getExternalData().getWorld().execute(() -> migrate(ref, store));
        });
    }

    public static void unregister() {
        for (var registration : REGISTRATIONS) registration.close();
        REGISTRATIONS.clear();
    }

    /** A hat taken out of the hat slot loses its worn flag wherever it lands. */
    public static final class ClearUnequippedFlags extends EntityEventSystem<EntityStore, InventoryChangeEvent> {
        public ClearUnequippedFlags() {
            super(InventoryChangeEvent.class);
        }

        @Override
        public Query<EntityStore> getQuery() {
            return ExtraEquipment.TYPE;
        }

        @Override
        public void handle(int index, ArchetypeChunk<EntityStore> chunk, Store<EntityStore> store,
                           CommandBuffer<EntityStore> buffer, InventoryChangeEvent event) {
            if (event.getComponentType() == ExtraEquipment.TYPE) return;
            var container = event.getItemContainer();
            for (short slot = 0; slot < container.getCapacity(); slot++) {
                var item = container.getItemStack(slot);
                if (ItemStack.isEmpty(item)) continue;
                if (HatRegistry.isHat(item.getItemId()) && HatItemFactory.isEquipped(item))
                    container.setItemStackForSlot(slot, HatItemFactory.setEquipped(item, false));
            }
        }
    }

    private static void migrate(Ref<EntityStore> ref, Store<EntityStore> store) {
        if (!ref.isValid() || ref.getStore() != store) return;
        var equipment = ExtraEquipment.ensure(ref, store);
        if (equipment.isLegacyMigrated(ExtraEquipment.HAT)) return;
        var storage = store.getComponent(ref, InventoryComponent.Storage.getComponentType());
        if (storage != null) {
            var source = storage.getInventory();
            ItemStack item = source.getItemStack(LEGACY_STORAGE_SLOT);
            if (!ItemStack.isEmpty(item) && ExtraEquipment.accepts(ExtraEquipment.HAT, item)
                    && ItemStack.isEmpty(equipment.getInventory().getItemStack(ExtraEquipment.HAT))) {
                source.moveItemStackFromSlotToSlot(LEGACY_STORAGE_SLOT, item.getQuantity(), equipment.getInventory(), ExtraEquipment.HAT);
            }
        }
        equipment.markLegacyMigrated(ExtraEquipment.HAT);
    }
}
