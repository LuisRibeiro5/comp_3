package render;

import java.io.IOException;
import java.nio.FloatBuffer;
import java.util.List;
import org.lwjgl.BufferUtils;
import org.lwjgl.util.vector.Matrix4f;
import org.lwjgl.util.vector.Vector3f;
import combat.Weapon;
import config.GameConfig;
import enemy.ZombieEnemy;
import items.CollectibleItem;
import lighting.LightManager;
import lighting.Torch;
import model.Md2Model;
import obj.ObjModel;
import player.Camera;
import player.Player;
import shaders.LitEntityShader;
import util.TextureLoader;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL13.*;
import static org.lwjgl.opengl.GL20.*;

/**
 * Renderiza todos os modelos 3D do mundo (zumbis MD2 animados, tochas, cruz de cura verde,
 * caixa de municao amarela) e a arma em primeira pessoa com iluminacao dinamica integrada.
 */
public class EntityRenderer {
    private LitEntityShader shader;
    private final FloatBuffer matBuf = BufferUtils.createFloatBuffer(16);

    private Md2Model zombieModel;
    private ObjModel weaponModel;
    private ObjModel torchModel;
    private ObjModel healthCrossModel;
    private ObjModel ammoBoxModel;

    private int texZombie;
    private int texWeapon;
    private int texTorch;
    private int texHealth;
    private int texAmmo;

    public void init() {
        shader = new LitEntityShader();

        zombieModel = new Md2Model();
        try {
            zombieModel.load("assets/models/zombies/zombie.md2");
        } catch (IOException e) {
            throw new RuntimeException("Falha ao carregar modelo MD2 de zumbi!", e);
        }

        weaponModel = new ObjModel();
        weaponModel.loadObj("assets/weapons/pistol.obj");
        weaponModel.load();

        torchModel = new ObjModel();
        torchModel.loadObj("assets/models/torch.obj");
        torchModel.load();

        healthCrossModel = new ObjModel();
        healthCrossModel.loadObj("assets/items/health_cross.obj");
        healthCrossModel.load();

        ammoBoxModel = new ObjModel();
        ammoBoxModel.loadObj("assets/items/ammo_box.obj");
        ammoBoxModel.load();

        texZombie = TextureLoader.loadTexture_from_image("assets/textures/zombie_skin.png", false);
        texWeapon = TextureLoader.loadTexture_from_image("assets/textures/weapon_tex.png", false);
        texTorch = TextureLoader.loadTexture_from_image("assets/textures/torch_tex.png", false);
        texHealth = TextureLoader.loadTexture_from_image("assets/textures/cross_green.png", false);
        texAmmo = TextureLoader.loadTexture_from_image("assets/textures/ammo_box.png", false);
    }

    public void renderWorldEntities(
            Camera cam,
            Matrix4f view,
            Matrix4f proj,
            LightManager lights,
            List<ZombieEnemy> zombies,
            List<Torch> torches,
            List<CollectibleItem> items) {

        shader.start();
        uploadMatrix("view", view);
        uploadMatrix("projection", proj);
        lights.uploadToShader(shader.programID, cam);
        glUniform1i(shader.loc("tex"), 0);
        glActiveTexture(GL_TEXTURE0);

        // 1. Zumbis MD2 com interpolacao de frames
        glBindTexture(GL_TEXTURE_2D, texZombie);
        for (ZombieEnemy z : zombies) {
            Matrix4f model = new Matrix4f();
            model.setIdentity();
            model.translate(new Vector3f(z.x, z.y, z.z));
            model.rotate(z.yaw, new Vector3f(0, 1, 0));
            uploadMatrix("model", model);

            if (z.isFlashingHit()) {
                glUniform3f(shader.loc("uTint"), 1.6f, 0.45f, 0.45f);
                glUniform1f(shader.loc("uEmissive"), 0.25f);
            } else {
                glUniform3f(shader.loc("uTint"), 1.0f, 1.0f, 1.0f);
                glUniform1f(shader.loc("uEmissive"), 0.0f);
            }
            zombieModel.drawInterpolated(z.getFrameA(), z.getFrameB(), z.getInterpolationAlpha());
        }

        // 2. Tochas nas paredes
        glBindTexture(GL_TEXTURE_2D, texTorch);
        glUniform3f(shader.loc("uTint"), 1.0f, 1.0f, 1.0f);
        glUniform1f(shader.loc("uEmissive"), 0.75f);
        for (Torch t : torches) {
            Matrix4f model = new Matrix4f();
            model.setIdentity();
            model.translate(new Vector3f(t.x, t.y, t.z));
            uploadMatrix("model", model);
            torchModel.draw();
        }

        // 3. Itens coletaveis (rotacao continua + brilho proprio)
        for (CollectibleItem item : items) {
            if (!item.active) continue;
            Matrix4f model = new Matrix4f();
            model.setIdentity();
            model.translate(new Vector3f(item.x, item.y, item.z));
            model.rotate(item.rotationY, new Vector3f(0, 1, 0));
            uploadMatrix("model", model);

            if (item.type == CollectibleItem.Type.HEALTH) {
                glBindTexture(GL_TEXTURE_2D, texHealth);
                glUniform3f(shader.loc("uTint"), 0.35f, 1.25f, 0.45f);
                glUniform1f(shader.loc("uEmissive"), 0.65f);
                healthCrossModel.draw();
            } else {
                glBindTexture(GL_TEXTURE_2D, texAmmo);
                glUniform3f(shader.loc("uTint"), 1.2f, 1.05f, 0.35f);
                glUniform1f(shader.loc("uEmissive"), 0.60f);
                ammoBoxModel.draw();
            }
        }

        shader.stop();
    }

    /**
     * Renderiza a arma 3D na regiao central inferior da tela,
     * em camada separada do cenario para nunca atravessar paredes.
     */
    public void renderFirstPersonWeapon(Player player, Weapon weapon, Matrix4f proj, LightManager lights) {
        glClear(GL_DEPTH_BUFFER_BIT);

        shader.start();
        Matrix4f identityView = new Matrix4f();
        identityView.setIdentity();
        uploadMatrix("view", identityView);
        uploadMatrix("projection", proj);

        // Iluminacao suave propria para a arma em primeira pessoa
        glUniform3f(shader.loc("uAmbient"), 0.42f, 0.42f, 0.46f);
        glUniform3f(shader.loc("uFlashPos"), 0.0f, 0.0f, 0.2f);
        glUniform3f(shader.loc("uFlashDir"), 0.0f, 0.0f, -1.0f);
        glUniform1f(shader.loc("uFlashInnerCos"), 0.5f);
        glUniform1f(shader.loc("uFlashOuterCos"), 0.1f);
        glUniform1f(shader.loc("uFlashRange"), 5.0f);
        glUniform1f(shader.loc("uFlashIntensity"), 1.1f + weapon.recoilAmount * 1.4f);
        glUniform3f(shader.loc("uFlashColor"), 1.0f, 0.92f, 0.78f);
        glUniform1i(shader.loc("uNumLights"), 0);

        float bobX = player.isMoving ? (float) Math.cos(player.walkBobPhase * 0.5f) * 0.018f : 0.0f;
        float bobY = player.isMoving ? (float) Math.abs(Math.sin(player.walkBobPhase * 0.5f)) * 0.018f : 0.0f;
        float recoilZ = weapon.recoilAmount * 0.09f;
        float recoilPitch = weapon.recoilAmount * 0.22f;

        Matrix4f model = new Matrix4f();
        model.setIdentity();
        // Posicionada na regiao central inferior da tela (estilo Wolfenstein 3D / DOOM)
        model.translate(new Vector3f(0.0f + bobX, -0.24f - bobY, -0.45f + recoilZ));
        model.rotate(recoilPitch, new Vector3f(1, 0, 0));

        uploadMatrix("model", model);
        glUniform3f(shader.loc("uTint"), 1.0f, 1.0f, 1.0f);
        glUniform1f(shader.loc("uEmissive"), weapon.recoilAmount * 0.45f);

        glActiveTexture(GL_TEXTURE0);
        glBindTexture(GL_TEXTURE_2D, texWeapon);
        glUniform1i(shader.loc("tex"), 0);

        weaponModel.draw();
        shader.stop();
    }

    private void uploadMatrix(String name, Matrix4f m) {
        matBuf.clear();
        m.store(matBuf);
        matBuf.flip();
        glUniformMatrix4fv(shader.loc(name), false, matBuf);
    }

    public void cleanUp() {
        shader.cleanUp();
        zombieModel.cleanUp();
        weaponModel.cleanUp();
        torchModel.cleanUp();
        healthCrossModel.cleanUp();
        ammoBoxModel.cleanUp();
        glDeleteTextures(texZombie);
        glDeleteTextures(texWeapon);
        glDeleteTextures(texTorch);
        glDeleteTextures(texHealth);
        glDeleteTextures(texAmmo);
    }
}
