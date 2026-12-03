#version 330 core

layout(location = 0) in vec2 aPos;
layout(location = 1) in vec2 aUv;

uniform vec2 uScreenSize;
out vec2 vUv;

void main() {
    float ndcX = (aPos.x / uScreenSize.x) * 2.0 - 1.0;
    float ndcY = 1.0 - (aPos.y / uScreenSize.y) * 2.0;
    vUv = aUv;
    gl_Position = vec4(ndcX, ndcY, 0.0, 1.0);
}
