package hud;

import java.nio.FloatBuffer;
import org.lwjgl.BufferUtils;
import player.Player;
import shaders.HudShader;
import util.TextureLoader;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL13.*;
import static org.lwjgl.opengl.GL15.*;
import static org.lwjgl.opengl.GL20.*;
import static org.lwjgl.opengl.GL30.*;

/**
 * Interface HUD 2D ortografica:
 * - Barra e valor de Vida
 * - Contador de Municao
 * - Pontuacao e Secao atual
 * - Mira central
 * - Efeito vermelho de dano quando atingido por zumbis
 * - Tela de Derrota (Game Over) com opcao de reinicio
 */
public class HudRenderer {
    private HudShader shader;
    private int vaoId;
    private int vboId;
    private int fontTex;
    private final FloatBuffer quadBuf = BufferUtils.createFloatBuffer(6 * 4);

    public void init() {
        shader = new HudShader();
        fontTex = TextureLoader.loadTexture_from_image("assets/textures/font.png", false);

        vaoId = glGenVertexArrays();
        glBindVertexArray(vaoId);
        vboId = glGenBuffers();
        glBindBuffer(GL_ARRAY_BUFFER, vboId);
        glBufferData(GL_ARRAY_BUFFER, 6L * 4 * Float.BYTES, GL_DYNAMIC_DRAW);
        glVertexAttribPointer(0, 2, GL_FLOAT, false, 4 * Float.BYTES, 0);
        glEnableVertexAttribArray(0);
        glVertexAttribPointer(1, 2, GL_FLOAT, false, 4 * Float.BYTES, 2L * Float.BYTES);
        glEnableVertexAttribArray(1);
        glBindBuffer(GL_ARRAY_BUFFER, 0);
        glBindVertexArray(0);
    }

    public void render(int screenW, int screenH, Player player, int section, boolean paused) {
        glDisable(GL_DEPTH_TEST);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        shader.start();
        glUniform2f(shader.loc("uScreenSize"), screenW, screenH);
        glUniform1i(shader.loc("uTex"), 0);

        // 1. Efeito de piscada vermelha ao receber dano
        if (player.damageFlashTimer > 0.0f) {
            float alpha = Math.min(0.55f, player.damageFlashTimer * 1.6f);
            drawRect(0, 0, screenW, screenH, 0.85f, 0.05f, 0.05f, alpha);
        }

        // 2. Mira central (quando vivo e nao pausado)
        if (!player.isDead() && !paused) {
            float cx = screenW * 0.5f;
            float cy = screenH * 0.5f;
            drawRect(cx - 10, cy - 1.5f, 20, 3, 1, 1, 1, 0.85f);
            drawRect(cx - 1.5f, cy - 10, 3, 20, 1, 1, 1, 0.85f);
        }

        // 3. Painel inferior do HUD
        float barH = 72;
        drawRect(16, screenH - barH - 16, 460, barH, 0.05f, 0.06f, 0.08f, 0.78f);

        // Barra de vida
        float hpRatio = Math.max(0.0f, player.health / player.maxHealth);
        drawRect(28, screenH - 52, 200, 22, 0.25f, 0.05f, 0.05f, 0.9f);
        drawRect(28, screenH - 52, 200 * hpRatio, 22,
                hpRatio > 0.4f ? 0.15f : 0.9f,
                hpRatio > 0.4f ? 0.85f : 0.2f,
                0.2f, 0.95f);

        drawText("VIDA: " + (int) Math.ceil(player.health) + "/" + (int) player.maxHealth,
                28, screenH - 78, 18, 1.0f, 1.0f, 1.0f, 1.0f);

        drawText("MUNICAO: " + player.ammo,
                250, screenH - 74, 20,
                player.ammo > 0 ? 1.0f : 1.0f,
                player.ammo > 0 ? 0.9f : 0.25f,
                player.ammo > 0 ? 0.25f : 0.25f, 1.0f);

        // Painel superior direito: Pontuacao e Secao
        drawRect(screenW - 290, 16, 274, 62, 0.05f, 0.06f, 0.08f, 0.75f);
        drawText("PONTOS: " + player.score, screenW - 276, 26, 18, 0.95f, 0.95f, 0.95f, 1.0f);
        drawText("SECAO:  " + section, screenW - 276, 50, 18, 0.65f, 0.90f, 1.0f, 1.0f);

        // 4. Tela de Pausa
        if (paused && !player.isDead()) {
            drawRect(0, 0, screenW, screenH, 0.0f, 0.0f, 0.0f, 0.55f);
            drawText("JOGO PAUSADO", screenW * 0.5f - 145, screenH * 0.5f - 40, 28, 1, 1, 1, 1);
            drawText("ESC: CONTINUAR  |  Q: SAIR", screenW * 0.5f - 210, screenH * 0.5f + 10, 18, 0.85f, 0.85f, 0.85f, 1);
        }

        // 5. Tela de Derrota (Game Over)
        if (player.isDead()) {
            drawRect(0, 0, screenW, screenH, 0.35f, 0.0f, 0.0f, 0.78f);
            drawText("VOCE MORREU!", screenW * 0.5f - 165, screenH * 0.5f - 65, 34, 1.0f, 0.2f, 0.2f, 1.0f);
            drawText("PONTUACAO FINAL: " + player.score, screenW * 0.5f - 165, screenH * 0.5f - 10, 22, 1.0f, 1.0f, 1.0f, 1.0f);
            drawText("PRESSIONE [R] PARA REINICIAR", screenW * 0.5f - 215, screenH * 0.5f + 35, 18, 1.0f, 0.92f, 0.4f, 1.0f);
            drawText("PRESSIONE [ESC] PARA SAIR", screenW * 0.5f - 185, screenH * 0.5f + 65, 18, 0.85f, 0.85f, 0.85f, 1.0f);
        }

        shader.stop();
        glDisable(GL_BLEND);
        glEnable(GL_DEPTH_TEST);
    }

    private void drawRect(float x, float y, float w, float h, float r, float g, float b, float a) {
        glUniform1i(shader.loc("uUseTex"), 0);
        glUniform4f(shader.loc("uColor"), r, g, b, a);
        submitQuad(x, y, x + w, y + h, 0, 0, 1, 1);
    }

    private void drawText(String text, float x, float y, float size, float r, float g, float b, float a) {
        glUniform1i(shader.loc("uUseTex"), 1);
        glUniform4f(shader.loc("uColor"), r, g, b, a);
        glActiveTexture(GL_TEXTURE0);
        glBindTexture(GL_TEXTURE_2D, fontTex);

        float adv = size * 0.72f;
        float curX = x;
        for (int i = 0; i < text.length(); i++) {
            int code = text.charAt(i);
            if (code < 32 || code > 126) code = 32;
            int col = code % 16;
            int row = code / 16;
            float u0 = col / 16.0f;
            float v0 = row / 8.0f;
            float u1 = (col + 1) / 16.0f;
            float v1 = (row + 1) / 8.0f;
            submitQuad(curX, y, curX + size, y + size, u0, v0, u1, v1);
            curX += adv;
        }
    }

    private void submitQuad(float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1) {
        quadBuf.clear();
        quadBuf.put(x0).put(y0).put(u0).put(v0);
        quadBuf.put(x1).put(y0).put(u1).put(v0);
        quadBuf.put(x1).put(y1).put(u1).put(v1);
        quadBuf.put(x0).put(y0).put(u0).put(v0);
        quadBuf.put(x1).put(y1).put(u1).put(v1);
        quadBuf.put(x0).put(y1).put(u0).put(v1);
        quadBuf.flip();

        glBindVertexArray(vaoId);
        glBindBuffer(GL_ARRAY_BUFFER, vboId);
        glBufferSubData(GL_ARRAY_BUFFER, 0, quadBuf);
        glDrawArrays(GL_TRIANGLES, 0, 6);
        glBindVertexArray(0);
    }

    public void cleanUp() {
        shader.cleanUp();
        glDeleteBuffers(vboId);
        glDeleteVertexArrays(vaoId);
        glDeleteTextures(fontTex);
    }
}
