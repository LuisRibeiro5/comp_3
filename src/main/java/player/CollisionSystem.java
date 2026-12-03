package player;

import config.GameConfig;
import map.GameMap;

/**
 * Sistema de colisao contra paredes, limites do mapa, chao e teto.
 * Utiliza sub-passos e separacao por eixos para movimento suave sem atravessar paredes.
 */
public class CollisionSystem {

    public static boolean isCircleFree(GameMap map, float x, float z, float radius) {
        if (x - radius < 0.05f || z - radius < 0.05f ||
            x + radius > map.width - 0.05f || z + radius > map.height - 0.05f) {
            return false;
        }
        int minX = (int) Math.floor(x - radius);
        int maxX = (int) Math.floor(x + radius);
        int minZ = (int) Math.floor(z - radius);
        int maxZ = (int) Math.floor(z + radius);

        for (int gz = minZ; gz <= maxZ; gz++) {
            for (int gx = minX; gx <= maxX; gx++) {
                if (map.isSolid(gx, gz)) {
                    float closestX = Math.max(gx, Math.min(x, gx + 1.0f));
                    float closestZ = Math.max(gz, Math.min(z, gz + 1.0f));
                    float dx = x - closestX;
                    float dz = z - closestZ;
                    if (dx * dx + dz * dz < radius * radius) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    public static float[] moveWithCollision(GameMap map, float x, float z, float dx, float dz, float radius) {
        int steps = Math.max(1, (int) Math.ceil(Math.hypot(dx, dz) / 0.1f));
        float stepX = dx / steps;
        float stepZ = dz / steps;

        float nx = x;
        float nz = z;

        for (int i = 0; i < steps; i++) {
            if (isCircleFree(map, nx + stepX, nz, radius)) {
                nx += stepX;
            }
            if (isCircleFree(map, nx, nz + stepZ, radius)) {
                nz += stepZ;
            }
        }
        return new float[] { nx, nz };
    }

    public static float clampVertical(float y) {
        float minY = 0.35f;
        float maxY = GameConfig.WALL_HEIGHT - 0.35f;
        return Math.max(minY, Math.min(maxY, y));
    }
}
