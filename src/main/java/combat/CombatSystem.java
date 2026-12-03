package combat;

import java.util.List;
import config.GameConfig;
import enemy.ZombieEnemy;
import items.ItemManager;
import lighting.LightManager;
import map.GameMap;
import player.Player;

/**
 * Sistema de combate e disparos por Ray Casting alinhado ao centro da camera.
 */
public class CombatSystem {

    public static void tryShoot(
            Player player,
            Weapon weapon,
            GameMap map,
            List<ZombieEnemy> zombies,
            ItemManager itemManager,
            LightManager lightManager) {

        if (player.isDead() || !weapon.canFire(player.ammo)) {
            return;
        }

        player.ammo--;
        weapon.triggerFire();
        lightManager.triggerMuzzleFlash();

        float ox = player.camera.x;
        float oz = player.camera.z;
        float dx = player.camera.getForwardX();
        float dz = player.camera.getForwardZ();

        // 1. Distancia ate a primeira parede na direcao do tiro
        float wallDist = raycastWallDistance(map, ox, oz, dx, dz, GameConfig.WEAPON_RANGE);

        // 2. Encontrar o zumbi vivo mais proximo interceptado pelo raio antes da parede
        ZombieEnemy closestHit = null;
        float closestDist = wallDist;

        for (ZombieEnemy z : zombies) {
            if (!z.alive) continue;
            float toX = z.x - ox;
            float toZ = z.z - oz;
            float proj = toX * dx + toZ * dz;
            if (proj <= 0.0f || proj >= closestDist) continue;

            float perpSq = (toX * toX + toZ * toZ) - (proj * proj);
            float r = GameConfig.ZOMBIE_HIT_RADIUS;
            if (perpSq <= r * r) {
                closestDist = proj;
                closestHit = z;
            }
        }

        if (closestHit != null) {
            boolean died = closestHit.takeDamage(GameConfig.WEAPON_DAMAGE);
            if (died) {
                player.score += GameConfig.SCORE_PER_ZOMBIE;
                itemManager.trySpawnDrop(closestHit.x, closestHit.z);
            }
        }
    }

    private static float raycastWallDistance(GameMap map, float ox, float oz, float dx, float dz, float maxDist) {
        float step = 0.05f;
        for (float t = 0.1f; t < maxDist; t += step) {
            int gx = (int) Math.floor(ox + dx * t);
            int gz = (int) Math.floor(oz + dz * t);
            if (map.isSolid(gx, gz)) {
                return t;
            }
        }
        return maxDist;
    }
}
