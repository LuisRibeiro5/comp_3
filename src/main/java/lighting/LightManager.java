package lighting;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import config.GameConfig;
import items.CollectibleItem;
import player.Camera;

import static org.lwjgl.opengl.GL20.*;

/**
 * Gerencia todas as fontes de luz dinamicas do jogo:
 * - Lanterna do jogador (cone direcional sem modelo visivel)
 * - Tochas nas paredes (tonalidade quente de fogo com tremulacao)
 * - Itens coletaveis (cura = luz verde, municao = luz amarela)
 * - Flash momentaneo de disparo da arma
 */
public class LightManager {
    public static final int MAX_SHADER_LIGHTS = 32;

    private final List<PointLight> frameLights = new ArrayList<>();
    private float muzzleFlashTimer = 0.0f;

    public void triggerMuzzleFlash() {
        muzzleFlashTimer = 0.08f;
    }

    public void update(float dt, float totalTime, Camera cam, List<Torch> torches, List<CollectibleItem> items) {
        if (muzzleFlashTimer > 0.0f) {
            muzzleFlashTimer = Math.max(0.0f, muzzleFlashTimer - dt);
        }

        frameLights.clear();

        // 1. Muzzle flash
        if (muzzleFlashTimer > 0.0f) {
            float fx = cam.x + cam.getForwardX() * 0.55f;
            float fz = cam.z + cam.getForwardZ() * 0.55f;
            frameLights.add(new PointLight(fx, cam.y - 0.15f, fz, 1.0f, 0.78f, 0.35f, 7.0f, 2.2f));
        }

        // 2. Itens coletaveis (prioridade alta para destacar drops)
        for (CollectibleItem item : items) {
            if (!item.active) continue;
            if (item.type == CollectibleItem.Type.HEALTH) {
                frameLights.add(new PointLight(
                    item.x, item.y + 0.25f, item.z,
                    0.15f, 1.0f, 0.30f,
                    GameConfig.ITEM_LIGHT_RANGE, GameConfig.ITEM_LIGHT_INTENSITY
                ));
            } else {
                frameLights.add(new PointLight(
                    item.x, item.y + 0.25f, item.z,
                    1.0f, 0.85f, 0.15f,
                    GameConfig.ITEM_LIGHT_RANGE, GameConfig.ITEM_LIGHT_INTENSITY
                ));
            }
        }

        // 3. Tochas nas paredes
        for (Torch t : torches) {
            float intensity = t.getFlickerIntensity(totalTime, GameConfig.TORCH_LIGHT_INTENSITY);
            frameLights.add(new PointLight(
                t.x, t.y + 0.12f, t.z,
                1.0f, 0.56f, 0.20f,
                GameConfig.TORCH_LIGHT_RANGE, intensity
            ));
        }

        // Ordenar pelas mais proximas da camera para manter as 32 mais relevantes ativas no shader
        if (frameLights.size() > MAX_SHADER_LIGHTS) {
            frameLights.sort(Comparator.comparingDouble(l -> {
                double dx = l.x - cam.x;
                double dz = l.z - cam.z;
                return dx * dx + dz * dz;
            }));
        }
    }

    public void uploadToShader(int programId, Camera cam) {
        glUniform3f(glGetUniformLocation(programId, "uAmbient"),
                GameConfig.AMBIENT_R, GameConfig.AMBIENT_G, GameConfig.AMBIENT_B);

        glUniform3f(glGetUniformLocation(programId, "uFlashPos"), cam.x, cam.y, cam.z);
        glUniform3f(glGetUniformLocation(programId, "uFlashDir"), cam.getForwardX(), 0.0f, cam.getForwardZ());
        glUniform1f(glGetUniformLocation(programId, "uFlashInnerCos"),
                (float) Math.cos(Math.toRadians(GameConfig.FLASHLIGHT_INNER_DEG)));
        glUniform1f(glGetUniformLocation(programId, "uFlashOuterCos"),
                (float) Math.cos(Math.toRadians(GameConfig.FLASHLIGHT_OUTER_DEG)));
        glUniform1f(glGetUniformLocation(programId, "uFlashRange"), GameConfig.FLASHLIGHT_RANGE);
        glUniform1f(glGetUniformLocation(programId, "uFlashIntensity"), GameConfig.FLASHLIGHT_INTENSITY);
        glUniform3f(glGetUniformLocation(programId, "uFlashColor"), 1.0f, 0.96f, 0.88f);

        int count = Math.min(frameLights.size(), MAX_SHADER_LIGHTS);
        glUniform1i(glGetUniformLocation(programId, "uNumLights"), count);

        for (int i = 0; i < count; i++) {
            PointLight l = frameLights.get(i);
            glUniform4f(glGetUniformLocation(programId, "uLightPosRange[" + i + "]"), l.x, l.y, l.z, l.range);
            glUniform4f(glGetUniformLocation(programId, "uLightColorInt[" + i + "]"), l.r, l.g, l.b, l.intensity);
        }
    }
}
