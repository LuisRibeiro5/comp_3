package enemy;

import config.GameConfig;
import map.GameMap;
import map.Pathfinder;
import model.Md2Animation;
import player.CollisionSystem;
import player.Player;

public class ZombieEnemy {
    public float x;
    public float y = 0.0f;
    public float z;
    public float yaw = 0.0f;

    public float health;
    public boolean alive = true;
    public boolean removeFlag = false;

    public Md2Animation currentAnim = Md2Animation.IDLE;
    public float animTime = 0.0f;
    private float attackCooldown = 0.0f;
    private float hitFlashTimer = 0.0f;
    private float pathRecalcTimer = 0.0f;
    private float waypointX;
    private float waypointZ;
    private float deathStayTimer = 0.0f;

    public ZombieEnemy(float x, float z, int sectionIndex) {
        this.x = x;
        this.z = z;
        this.waypointX = x;
        this.waypointZ = z;
        this.health = GameConfig.ZOMBIE_BASE_HEALTH + (sectionIndex - 1) * 15.0f;
    }

    public void setAnimation(Md2Animation anim) {
        if (this.currentAnim != anim) {
            this.currentAnim = anim;
            this.animTime = 0.0f;
        }
    }

    public void update(float dt, GameMap map, Player player) {
        if (hitFlashTimer > 0.0f) {
            hitFlashTimer = Math.max(0.0f, hitFlashTimer - dt);
        }
        if (attackCooldown > 0.0f) {
            attackCooldown = Math.max(0.0f, attackCooldown - dt);
        }

        if (!alive) {
            animTime += dt * currentAnim.fps;
            deathStayTimer += dt;
            if (deathStayTimer > 4.0f) {
                removeFlag = true;
            }
            return;
        }

        float dx = player.camera.x - x;
        float dz = player.camera.z - z;
        float dist = (float) Math.hypot(dx, dz);

        if (dist <= GameConfig.ZOMBIE_ATTACK_RANGE) {
            // Atacar jogador
            yaw = (float) Math.atan2(dx, dz);
            setAnimation(Md2Animation.ATTACK);
            if (attackCooldown <= 0.0f) {
                player.takeDamage(GameConfig.ZOMBIE_ATTACK_DAMAGE);
                attackCooldown = GameConfig.ZOMBIE_ATTACK_COOLDOWN;
            }
        } else {
            // Perseguir usando pathfinding em grade (nao atravessa paredes)
            pathRecalcTimer -= dt;
            if (pathRecalcTimer <= 0.0f) {
                float[] wp = Pathfinder.getNextWaypoint(map, x, z, player.camera.x, player.camera.z);
                waypointX = wp[0];
                waypointZ = wp[1];
                pathRecalcTimer = 0.25f;
            }

            float wx = waypointX - x;
            float wz = waypointZ - z;
            float wdist = (float) Math.hypot(wx, wz);

            if (wdist > 0.05f) {
                float step = GameConfig.ZOMBIE_MOVE_SPEED * dt;
                float mx = (wx / wdist) * step;
                float mz = (wz / wdist) * step;
                float[] next = CollisionSystem.moveWithCollision(map, x, z, mx, mz, 0.28f);
                x = next[0];
                z = next[1];
                yaw = (float) Math.atan2(wx, wz);
                setAnimation(Md2Animation.WALK);
            } else {
                setAnimation(Md2Animation.IDLE);
            }
        }

        animTime += dt * currentAnim.fps;
    }

    public boolean takeDamage(float damage) {
        if (!alive) return false;
        health -= damage;
        hitFlashTimer = 0.14f;
        if (health <= 0.0f) {
            alive = false;
            setAnimation(Md2Animation.DEATH);
            return true; // morreu neste golpe
        }
        return false;
    }

    public boolean isFlashingHit() {
        return hitFlashTimer > 0.0f;
    }

    public int getFrameA() {
        int count = currentAnim.endFrame - currentAnim.startFrame + 1;
        int idx = (int) Math.floor(animTime);
        if (currentAnim.loop) {
            return currentAnim.startFrame + (idx % count);
        } else {
            return Math.min(currentAnim.endFrame, currentAnim.startFrame + idx);
        }
    }

    public int getFrameB() {
        int count = currentAnim.endFrame - currentAnim.startFrame + 1;
        int idx = (int) Math.floor(animTime) + 1;
        if (currentAnim.loop) {
            return currentAnim.startFrame + (idx % count);
        } else {
            return Math.min(currentAnim.endFrame, currentAnim.startFrame + idx);
        }
    }

    public float getInterpolationAlpha() {
        if (!currentAnim.loop && getFrameA() >= currentAnim.endFrame) {
            return 0.0f;
        }
        return animTime - (float) Math.floor(animTime);
    }
}
