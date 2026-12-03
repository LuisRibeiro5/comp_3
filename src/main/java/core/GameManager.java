package core;

import java.util.Iterator;
import org.lwjgl.util.vector.Matrix4f;
import combat.CombatSystem;
import combat.Weapon;
import config.GameConfig;
import enemy.ZombieEnemy;
import hud.HudRenderer;
import items.ItemManager;
import lighting.LightManager;
import player.Camera;
import player.Player;
import render.EntityRenderer;
import render.RayCastRenderer;

import static org.lwjgl.opengl.GL11.*;

/**
 * Orquestrador principal do jogo FPS:
 * integra geracao procedural, Ray Casting na GPU, zumbis MD2, combate,
 * itens coletaveis, iluminacao dinamica e HUD.
 */
public class GameManager {
    public Player player;
    public Weapon weapon;
    public LevelManager levelManager;
    public ItemManager itemManager;
    public LightManager lightManager;

    private RayCastRenderer rayCastRenderer;
    private EntityRenderer entityRenderer;
    private HudRenderer hudRenderer;

    public boolean paused = false;
    private float totalTime = 0.0f;

    public void init() {
        player = new Player(1.5f, 1.5f);
        weapon = new Weapon();
        levelManager = new LevelManager();
        itemManager = new ItemManager();
        lightManager = new LightManager();

        rayCastRenderer = new RayCastRenderer();
        rayCastRenderer.init();

        entityRenderer = new EntityRenderer();
        entityRenderer.init();

        hudRenderer = new HudRenderer();
        hudRenderer.init();

        // Carrega a Secao 1 proceduralmente
        levelManager.loadSection(1, player, itemManager);
    }

    public void restartGame() {
        paused = false;
        levelManager.loadSection(1, player, itemManager);
        player.resetForNewGame(levelManager.currentMap.spawnX, levelManager.currentMap.spawnZ);
    }

    public void shoot() {
        if (paused || player.isDead()) return;
        CombatSystem.tryShoot(player, weapon, levelManager.currentMap,
                levelManager.zombies, itemManager, lightManager);
    }

    public void update(float dt) {
        if (dt > 0.1f) dt = 0.1f; // evita saltos em lag spikes
        totalTime += dt;

        if (paused || player.isDead()) {
            return;
        }

        // 1. Movimentacao e colisoes do jogador
        player.update(dt, levelManager.currentMap);

        // 2. Arma
        weapon.update(dt);

        // 3. Zumbis (perseguicao, animacoes MD2, ataque)
        Iterator<ZombieEnemy> it = levelManager.zombies.iterator();
        while (it.hasNext()) {
            ZombieEnemy z = it.next();
            z.update(dt, levelManager.currentMap, player);
            if (z.removeFlag) {
                it.remove();
            }
        }

        // 4. Itens coletaveis (rotacao e coleta automatica)
        itemManager.update(dt, player);

        // 5. Iluminacao dinamica
        lightManager.update(dt, totalTime, player.camera, levelManager.torches, itemManager.items);

        // 6. Verificar aproximacao a porta de saida para avancar de secao
        if (levelManager.isPlayerAtExit(player)) {
            levelManager.loadSection(levelManager.currentSection + 1, player, itemManager);
        }
    }

    public void render(int screenW, int screenH) {
        glViewport(0, 0, screenW, screenH);
        glClearColor(0.015f, 0.015f, 0.02f, 1.0f);
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
        glEnable(GL_DEPTH_TEST);

        float aspect = (float) screenW / (float) Math.max(1, screenH);

        // 1. Renderizar cenario 3D por Ray Casting na GPU (escreve gl_FragDepth exato)
        rayCastRenderer.render(levelManager.currentMap, player.camera, lightManager, aspect);

        // 2. Renderizar entidades 3D (zumbis MD2, tochas, itens) sincronizadas com depth buffer
        Matrix4f view = player.camera.createViewMatrix();
        Matrix4f proj = Camera.createProjectionMatrix(GameConfig.FOV_DEGREES, aspect, GameConfig.Z_NEAR, GameConfig.Z_FAR);
        entityRenderer.renderWorldEntities(player.camera, view, proj, lightManager,
                levelManager.zombies, levelManager.torches, itemManager.items);

        // 3. Renderizar arma 3D em primeira pessoa (camada separada)
        if (!player.isDead()) {
            entityRenderer.renderFirstPersonWeapon(player, weapon, proj, lightManager);
        }

        // 4. Renderizar interface HUD 2D (vida, municao, pontos, dano, game over)
        hudRenderer.render(screenW, screenH, player, levelManager.currentSection, paused);
    }

    public void cleanUp() {
        levelManager.unloadCurrentSection(itemManager);
        rayCastRenderer.cleanUp();
        entityRenderer.cleanUp();
        hudRenderer.cleanUp();
    }
}
