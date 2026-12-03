package main;

import java.nio.IntBuffer;
import org.lwjgl.Version;
import org.lwjgl.glfw.GLFWErrorCallback;
import org.lwjgl.glfw.GLFWVidMode;
import org.lwjgl.opengl.GL;
import org.lwjgl.system.MemoryStack;
import config.GameConfig;
import core.GameManager;

import static org.lwjgl.glfw.Callbacks.glfwFreeCallbacks;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.system.MemoryStack.stackPush;
import static org.lwjgl.system.MemoryUtil.NULL;

/**
 * Ponto de entrada principal (baseado na estrutura original de Opengl09_Bilboard_Cenario).
 * Inicializa janela GLFW, contexto OpenGL 3.3, captura de mouse e loop com Delta Time.
 */
public class Main3D {
    private long window;
    private int windowWidth = GameConfig.WINDOW_WIDTH;
    private int windowHeight = GameConfig.WINDOW_HEIGHT;

    private GameManager game;
    private boolean firstMouse = true;
    private double lastMouseX = 0.0;

    public void run() {
        System.out.println("Iniciando JogoFPS com LWJGL " + Version.getVersion());
        init();
        loop();

        game.cleanUp();
        glfwFreeCallbacks(window);
        glfwDestroyWindow(window);
        glfwTerminate();
        GLFWErrorCallback cb = glfwSetErrorCallback(null);
        if (cb != null) cb.free();
    }

    private void init() {
        GLFWErrorCallback.createPrint(System.err).set();
        if (!glfwInit()) {
            throw new IllegalStateException("Nao foi possivel inicializar GLFW");
        }

        glfwDefaultWindowHints();
        glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE);
        glfwWindowHint(GLFW_RESIZABLE, GLFW_TRUE);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 3);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 3);
        glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_COMPAT_PROFILE);

        window = glfwCreateWindow(windowWidth, windowHeight, GameConfig.WINDOW_TITLE, NULL, NULL);
        if (window == NULL) {
            throw new RuntimeException("Falha ao criar janela GLFW");
        }

        glfwSetFramebufferSizeCallback(window, (win, w, h) -> {
            if (w > 0 && h > 0) {
                windowWidth = w;
                windowHeight = h;
            }
        });

        glfwSetKeyCallback(window, (win, key, scancode, action, mods) -> {
            if (game == null) return;

            if (key == GLFW_KEY_ESCAPE && action == GLFW_PRESS) {
                if (game.player.isDead()) {
                    glfwSetWindowShouldClose(window, true);
                } else {
                    game.paused = !game.paused;
                    glfwSetInputMode(window, GLFW_CURSOR,
                            game.paused ? GLFW_CURSOR_NORMAL : GLFW_CURSOR_DISABLED);
                    firstMouse = true;
                }
            }

            if (key == GLFW_KEY_Q && action == GLFW_PRESS && game.paused) {
                glfwSetWindowShouldClose(window, true);
            }

            if (key == GLFW_KEY_R && action == GLFW_PRESS && game.player.isDead()) {
                game.restartGame();
                glfwSetInputMode(window, GLFW_CURSOR, GLFW_CURSOR_DISABLED);
                firstMouse = true;
            }

            boolean pressed = (action == GLFW_PRESS || action == GLFW_REPEAT);
            if (action == GLFW_PRESS || action == GLFW_RELEASE) {
                boolean state = (action == GLFW_PRESS);
                if (key == GLFW_KEY_W) game.player.moveForward = state;
                if (key == GLFW_KEY_S) game.player.moveBackward = state;
                if (key == GLFW_KEY_A) game.player.moveLeft = state;
                if (key == GLFW_KEY_D) game.player.moveRight = state;
            }
        });

        glfwSetCursorPosCallback(window, (win, xpos, ypos) -> {
            if (game == null || game.paused || game.player.isDead()) return;
            if (firstMouse) {
                lastMouseX = xpos;
                firstMouse = false;
                return;
            }
            double dx = xpos - lastMouseX;
            lastMouseX = xpos;
            game.player.rotateYaw((float) (dx * GameConfig.MOUSE_SENSITIVITY));
        });

        glfwSetMouseButtonCallback(window, (win, button, action, mods) -> {
            if (game == null) return;
            if (button == GLFW_MOUSE_BUTTON_LEFT && action == GLFW_PRESS) {
                game.shoot();
            }
        });

        try (MemoryStack stack = stackPush()) {
            IntBuffer pWidth = stack.mallocInt(1);
            IntBuffer pHeight = stack.mallocInt(1);
            glfwGetWindowSize(window, pWidth, pHeight);
            GLFWVidMode vidmode = glfwGetVideoMode(glfwGetPrimaryMonitor());
            if (vidmode != null) {
                glfwSetWindowPos(window,
                        (vidmode.width() - pWidth.get(0)) / 2,
                        (vidmode.height() - pHeight.get(0)) / 2);
            }
        }

        glfwMakeContextCurrent(window);
        glfwSwapInterval(1);
        glfwShowWindow(window);
        glfwSetInputMode(window, GLFW_CURSOR, GLFW_CURSOR_DISABLED);
    }

    private void loop() {
        GL.createCapabilities();

        game = new GameManager();
        game.init();

        double lastTime = glfwGetTime();
        double fpsTimer = lastTime;
        int frames = 0;

        while (!glfwWindowShouldClose(window)) {
            double now = glfwGetTime();
            float dt = (float) (now - lastTime);
            lastTime = now;

            game.update(dt);
            game.render(windowWidth, windowHeight);

            glfwSwapBuffers(window);
            glfwPollEvents();

            frames++;
            if (now - fpsTimer >= 1.0) {
                glfwSetWindowTitle(window, GameConfig.WINDOW_TITLE + " | FPS: " + frames
                        + " | Secao: " + game.levelManager.currentSection);
                frames = 0;
                fpsTimer = now;
            }
        }
    }

    public static void main(String[] args) {
        new Main3D().run();
    }
}
