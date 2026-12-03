package player;

import config.GameConfig;
import map.GameMap;

public class Player {
    public Camera camera;
    public float health;
    public float maxHealth;
    public int ammo;
    public int maxAmmo;
    public int score;

    public boolean moveForward;
    public boolean moveBackward;
    public boolean moveLeft;
    public boolean moveRight;

    public float damageFlashTimer = 0.0f;
    public float walkBobPhase = 0.0f;
    public boolean isMoving = false;

    public Player(float startX, float startZ) {
        this.camera = new Camera(startX, GameConfig.EYE_HEIGHT, startZ, 0.0f);
        this.maxHealth = GameConfig.PLAYER_MAX_HEALTH;
        this.health = maxHealth;
        this.ammo = GameConfig.PLAYER_START_AMMO;
        this.maxAmmo = GameConfig.PLAYER_MAX_AMMO;
        this.score = 0;
    }

    public void resetPosition(float startX, float startZ) {
        camera.x = startX;
        camera.y = GameConfig.EYE_HEIGHT;
        camera.z = startZ;
    }

    public void resetForNewGame(float startX, float startZ) {
        resetPosition(startX, startZ);
        camera.yaw = 0.0f;
        health = maxHealth;
        ammo = GameConfig.PLAYER_START_AMMO;
        score = 0;
        damageFlashTimer = 0.0f;
    }

    public void rotateYaw(float deltaRad) {
        camera.yaw += deltaRad;
    }

    public void update(float dt, GameMap map) {
        if (damageFlashTimer > 0.0f) {
            damageFlashTimer = Math.max(0.0f, damageFlashTimer - dt);
        }

        float moveX = 0.0f;
        float moveZ = 0.0f;
        float fx = camera.getForwardX();
        float fz = camera.getForwardZ();
        float rx = camera.getRightX();
        float rz = camera.getRightZ();

        if (moveForward)  { moveX += fx; moveZ += fz; }
        if (moveBackward) { moveX -= fx; moveZ -= fz; }
        if (moveRight)    { moveX += rx; moveZ += rz; }
        if (moveLeft)     { moveX -= rx; moveZ -= rz; }

        float len = (float) Math.hypot(moveX, moveZ);
        if (len > 0.0001f) {
            moveX = (moveX / len) * GameConfig.PLAYER_MOVE_SPEED * dt;
            moveZ = (moveZ / len) * GameConfig.PLAYER_MOVE_SPEED * dt;
            float[] res = CollisionSystem.moveWithCollision(map, camera.x, camera.z, moveX, moveZ, GameConfig.PLAYER_RADIUS);
            camera.x = res[0];
            camera.z = res[1];
            isMoving = true;
            walkBobPhase += dt * 9.5f;
        } else {
            isMoving = false;
        }

        // Garante que nunca atravessa chao ou teto
        float bobY = isMoving ? (float) Math.sin(walkBobPhase) * 0.035f : 0.0f;
        camera.y = CollisionSystem.clampVertical(GameConfig.EYE_HEIGHT + bobY);
    }

    public void takeDamage(float amount) {
        if (health <= 0.0f) return;
        health = Math.max(0.0f, health - amount);
        damageFlashTimer = 0.35f;
    }

    public boolean heal(float amount) {
        if (health >= maxHealth) return false;
        health = Math.min(maxHealth, health + amount);
        return true;
    }

    public boolean addAmmo(int amount) {
        if (ammo >= maxAmmo) return false;
        ammo = Math.min(maxAmmo, ammo + amount);
        return true;
    }

    public boolean isDead() {
        return health <= 0.0f;
    }
}
