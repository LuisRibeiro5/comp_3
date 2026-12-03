package core;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import config.GameConfig;
import enemy.ZombieEnemy;
import items.CollectibleItem;
import items.ItemManager;
import lighting.Torch;
import map.GameMap;
import map.ProceduralMapGenerator;
import map.Room;
import player.Player;

/**
 * Gerencia o ciclo de vida das secoes procedurais:
 * descarrega completamente os dados da secao anterior antes de gerar a proxima.
 */
public class LevelManager {
    public int currentSection = 0;
    public GameMap currentMap;
    public final List<ZombieEnemy> zombies = new ArrayList<>();
    public final List<Torch> torches = new ArrayList<>();
    private final Random rng = new Random();

    public void loadSection(int sectionIndex, Player player, ItemManager itemManager) {
        // 1. Finalizar, descarregar e excluir os dados da secao anterior (sem acumular na memoria)
        unloadCurrentSection(itemManager);

        // 2. Gerar nova secao proceduralmente
        currentSection = sectionIndex;
        currentMap = ProceduralMapGenerator.generate(sectionIndex, System.nanoTime() ^ (sectionIndex * 9973L));

        // 3. Posicionar jogador no inicio da nova secao
        player.resetPosition(currentMap.spawnX, currentMap.spawnZ);

        // 4. Inicializar tochas nas paredes das salas
        spawnTorches();

        // 5. Inicializar zumbis nas salas (exceto sala inicial)
        spawnZombies(sectionIndex);

        // 6. Distribuir alguns itens iniciais pelo mapa
        spawnInitialItems(itemManager);

        System.out.println("[LevelManager] Secao " + currentSection + " gerada: "
                + currentMap.rooms.size() + " salas, " + zombies.size() + " zumbis, "
                + torches.size() + " tochas.");
    }

    public void unloadCurrentSection(ItemManager itemManager) {
        if (currentMap != null) {
            currentMap.destroy();
            currentMap = null;
        }
        zombies.clear();
        torches.clear();
        itemManager.clear();
    }

    public boolean isPlayerAtExit(Player player) {
        if (currentMap == null) return false;
        double dist = Math.hypot(player.camera.x - currentMap.exitWorldX,
                                 player.camera.z - currentMap.exitWorldZ);
        return dist <= GameConfig.EXIT_TRIGGER_DISTANCE;
    }

    private void spawnTorches() {
        for (Room r : currentMap.rooms) {
            // Colocar 1 ou 2 tochas presas nas paredes internas da sala
            float tx = r.x + 0.18f;
            float tz = r.centerZ() + 0.5f;
            if (currentMap.isSolid(r.x - 1, r.centerZ())) {
                torches.add(new Torch(tx, 1.65f, tz, rng.nextFloat() * 10.0f));
            }
            float tx2 = r.x + r.width - 0.18f;
            float tz2 = r.z + 0.5f;
            if (currentMap.isSolid(r.x + r.width, r.z)) {
                torches.add(new Torch(tx2, 1.65f, tz2, rng.nextFloat() * 10.0f));
            }
        }
    }

    private void spawnZombies(int sectionIndex) {
        for (int i = 1; i < currentMap.rooms.size(); i++) {
            Room r = currentMap.rooms.get(i);
            int count = 1 + rng.nextInt(2) + (sectionIndex > 2 ? 1 : 0);
            for (int k = 0; k < count; k++) {
                float zx = r.x + 0.8f + rng.nextFloat() * Math.max(0.5f, r.width - 1.6f);
                float zz = r.z + 0.8f + rng.nextFloat() * Math.max(0.5f, r.height - 1.6f);
                if (currentMap.isWalkable((int) Math.floor(zx), (int) Math.floor(zz))) {
                    zombies.add(new ZombieEnemy(zx, zz, sectionIndex));
                }
            }
        }
    }

    private void spawnInitialItems(ItemManager itemManager) {
        for (int i = 1; i < currentMap.rooms.size(); i += 2) {
            Room r = currentMap.rooms.get(i);
            float ix = r.centerX() + 0.5f;
            float iz = r.centerZ() + 0.5f;
            CollectibleItem.Type type = (i % 4 == 1) ? CollectibleItem.Type.AMMO : CollectibleItem.Type.HEALTH;
            itemManager.spawnItem(type, ix, iz);
        }
    }
}
