package model;

public enum Md2Animation {
    IDLE(0, 5, 5.0f, true),
    WALK(6, 17, 11.0f, true),
    ATTACK(18, 25, 11.0f, true),
    DEATH(26, 33, 9.0f, false);

    public final int startFrame;
    public final int endFrame;
    public final float fps;
    public final boolean loop;

    Md2Animation(int startFrame, int endFrame, float fps, boolean loop) {
        this.startFrame = startFrame;
        this.endFrame = endFrame;
        this.fps = fps;
        this.loop = loop;
    }
}
