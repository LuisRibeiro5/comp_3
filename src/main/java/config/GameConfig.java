package config;

/**
 * Configuracoes centralizadas do jogo FPS.
 * Ajuste vida, dano, velocidades, iluminacao, geracao procedural e drops aqui.
 */
public class GameConfig {
    // Janela e Camera
    public static final int WINDOW_WIDTH = 1280;
    public static final int WINDOW_HEIGHT = 720;
    public static final String WINDOW_TITLE = "Wolfenstein Zombie FPS - OpenGL RayCasting";
    public static final float FOV_DEGREES = 65.0f;
    public static final float Z_NEAR = 0.08f;
    public static final float Z_FAR = 60.0f;
    public static final float WALL_HEIGHT = 2.4f;
    public static final float EYE_HEIGHT = 1.2f;

    // Jogador
    public static final float PLAYER_MAX_HEALTH = 100.0f;
    public static final int PLAYER_START_AMMO = 36;
    public static final int PLAYER_MAX_AMMO = 120;
    public static final float PLAYER_MOVE_SPEED = 4.6f;
    public static final float PLAYER_RADIUS = 0.28f;
    public static final float MOUSE_SENSITIVITY = 0.0022f;

    // Arma e Combate
    public static final float WEAPON_FIRE_COOLDOWN = 0.26f;
    public static final float WEAPON_DAMAGE = 35.0f;
    public static final float WEAPON_RANGE = 25.0f;

    // Inimigos Zumbis
    public static final float ZOMBIE_BASE_HEALTH = 100.0f;
    public static final float ZOMBIE_MOVE_SPEED = 2.05f;
    public static final float ZOMBIE_ATTACK_RANGE = 1.15f;
    public static final float ZOMBIE_ATTACK_DAMAGE = 15.0f;
    public static final float ZOMBIE_ATTACK_COOLDOWN = 1.1f;
    public static final float ZOMBIE_HIT_RADIUS = 0.42f;
    public static final int SCORE_PER_ZOMBIE = 100;

    // Drops de Itens
    public static final float DROP_CHANCE = 0.70f;        // 70% de chance ao matar um zumbi
    public static final float HEALTH_DROP_RATIO = 0.45f;  // 45% cura, 55% municao
    public static final float HEALTH_PACK_AMOUNT = 30.0f;
    public static final int AMMO_PACK_AMOUNT = 14;
    public static final float ITEM_PICKUP_RADIUS = 0.85f;

    // Geracao Procedural
    public static final int BASE_MAP_SIZE = 30;
    public static final int MIN_ROOMS = 6;
    public static final int MAX_ROOMS = 10;
    public static final int MIN_ROOM_SIZE = 4;
    public static final int MAX_ROOM_SIZE = 7;
    public static final float EXIT_TRIGGER_DISTANCE = 1.35f;

    // Iluminacao
    public static final float AMBIENT_R = 0.08f;
    public static final float AMBIENT_G = 0.08f;
    public static final float AMBIENT_B = 0.10f;

    public static final float FLASHLIGHT_INNER_DEG = 14.0f;
    public static final float FLASHLIGHT_OUTER_DEG = 26.0f;
    public static final float FLASHLIGHT_RANGE = 16.0f;
    public static final float FLASHLIGHT_INTENSITY = 1.65f;

    public static final float TORCH_LIGHT_RANGE = 6.5f;
    public static final float TORCH_LIGHT_INTENSITY = 1.25f;

    public static final float ITEM_LIGHT_RANGE = 4.2f;
    public static final float ITEM_LIGHT_INTENSITY = 1.15f;
}
