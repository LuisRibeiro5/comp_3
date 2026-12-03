package combat;

import config.GameConfig;

public class Weapon {
    private float fireCooldown = 0.0f;
    public float recoilAmount = 0.0f;

    public void update(float dt) {
        if (fireCooldown > 0.0f) {
            fireCooldown = Math.max(0.0f, fireCooldown - dt);
        }
        if (recoilAmount > 0.0f) {
            recoilAmount = Math.max(0.0f, recoilAmount - dt * 5.5f);
        }
    }

    public boolean canFire(int ammo) {
        return ammo > 0 && fireCooldown <= 0.0f;
    }

    public void triggerFire() {
        fireCooldown = GameConfig.WEAPON_FIRE_COOLDOWN;
        recoilAmount = 1.0f;
    }
}
