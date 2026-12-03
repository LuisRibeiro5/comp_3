package items;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import config.GameConfig;
import player.Player;

public class ItemManager {
    public final List<CollectibleItem> items = new ArrayList<>();
    private final Random rng = new Random();

    public void clear() {
        items.clear();
    }

    public void spawnItem(CollectibleItem.Type type, float x, float z) {
        items.add(new CollectibleItem(type, x, z));
    }

    public void trySpawnDrop(float x, float z) {
        if (rng.nextFloat() <= GameConfig.DROP_CHANCE) {
            CollectibleItem.Type type = (rng.nextFloat() < GameConfig.HEALTH_DROP_RATIO)
                    ? CollectibleItem.Type.HEALTH
                    : CollectibleItem.Type.AMMO;
            spawnItem(type, x, z);
        }
    }

    public void update(float dt, Player player) {
        Iterator<CollectibleItem> it = items.iterator();
        while (it.hasNext()) {
            CollectibleItem item = it.next();
            if (!item.active) {
                it.remove();
                continue;
            }
            item.update(dt);

            float dx = player.camera.x - item.x;
            float dz = player.camera.z - item.z;
            if (Math.hypot(dx, dz) <= GameConfig.ITEM_PICKUP_RADIUS) {
                boolean collected = false;
                if (item.type == CollectibleItem.Type.HEALTH) {
                    collected = player.heal(GameConfig.HEALTH_PACK_AMOUNT);
                } else {
                    collected = player.addAmmo(GameConfig.AMMO_PACK_AMOUNT);
                }
                if (collected) {
                    item.active = false;
                    it.remove();
                }
            }
        }
    }
}
