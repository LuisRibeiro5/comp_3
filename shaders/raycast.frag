#version 330 core

in vec2 vNdc;
out vec4 out_Color;

// Map 2D grid stored as R8 texture (values 0..4 stored as cell/255.0)
uniform sampler2D uMapTex;
uniform int uMapWidth;
uniform int uMapHeight;
uniform float uWallHeight;

// Scenario external textures
uniform sampler2D uTexWall1;
uniform sampler2D uTexWall2;
uniform sampler2D uTexWall3;
uniform sampler2D uTexExit;
uniform sampler2D uTexFloor;
uniform sampler2D uTexCeiling;

// Camera parameters (matched with 3D perspective projection)
uniform vec3 uCamPos;
uniform vec3 uCamForward;
uniform vec3 uCamRight;
uniform vec3 uCamUp;
uniform float uTanHalfFov;
uniform float uAspect;
uniform float uNear;
uniform float uFar;

// Dynamic Lighting
uniform vec3 uAmbient;
uniform vec3 uFlashPos;
uniform vec3 uFlashDir;
uniform float uFlashInnerCos;
uniform float uFlashOuterCos;
uniform float uFlashRange;
uniform float uFlashIntensity;
uniform vec3 uFlashColor;

const int MAX_LIGHTS = 32;
uniform int uNumLights;
uniform vec4 uLightPosRange[MAX_LIGHTS]; // xyz = pos, w = range
uniform vec4 uLightColorInt[MAX_LIGHTS]; // rgb = color, a = intensity

int getCell(int gx, int gz) {
    if (gx < 0 || gz < 0 || gx >= uMapWidth || gz >= uMapHeight) {
        return 1;
    }
    vec2 uv = vec2((float(gx) + 0.5) / float(uMapWidth), (float(gz) + 0.5) / float(uMapHeight));
    float val = texture(uMapTex, uv).r;
    return int(floor(val * 255.0 + 0.5));
}

vec3 computeLighting(vec3 fragPos, vec3 normal, vec3 albedo, bool isExit) {
    vec3 totalLight = uAmbient;

    // 1. Player Flashlight (cone spotlight)
    vec3 toFrag = fragPos - uFlashPos;
    float distF = length(toFrag);
    if (distF < uFlashRange && distF > 0.001) {
        vec3 L = -toFrag / distF;
        float theta = dot(normalize(toFrag), normalize(uFlashDir));
        float epsilon = max(uFlashInnerCos - uFlashOuterCos, 0.0001);
        float spot = clamp((theta - uFlashOuterCos) / epsilon, 0.0, 1.0);
        float atten = clamp(1.0 - distF / uFlashRange, 0.0, 1.0);
        atten = atten * atten;
        float diff = max(dot(normal, L), 0.15);
        totalLight += uFlashColor * (uFlashIntensity * spot * atten * diff);
    }

    // 2. Dynamic Point Lights (torches, green heal cross, yellow ammo box, muzzle flash)
    for (int i = 0; i < uNumLights; i++) {
        vec3 lPos = uLightPosRange[i].xyz;
        float lRange = uLightPosRange[i].w;
        vec3 diffVec = lPos - fragPos;
        float d = length(diffVec);
        if (d < lRange && d > 0.001) {
            vec3 L = diffVec / d;
            float atten = clamp(1.0 - d / lRange, 0.0, 1.0);
            atten = atten * atten;
            float ndl = max(dot(normal, L), 0.12);
            totalLight += uLightColorInt[i].rgb * (uLightColorInt[i].a * atten * ndl);
        }
    }

    vec3 lit = albedo * totalLight;
    if (isExit) {
        // White background exit door self-illuminates clearly
        lit = mix(lit, albedo * 1.15, 0.85);
    }
    return lit;
}

void main() {
    // Non-normalized ray whose dot(rayDir, uCamForward) == 1.0
    vec3 rayDir = uCamForward + uCamRight * (vNdc.x * uTanHalfFov * uAspect) + uCamUp * (vNdc.y * uTanHalfFov);

    int mapX = int(floor(uCamPos.x));
    int mapZ = int(floor(uCamPos.z));

    float rx = (abs(rayDir.x) < 1e-6) ? 1e-6 : rayDir.x;
    float rz = (abs(rayDir.z) < 1e-6) ? 1e-6 : rayDir.z;

    float deltaDistX = abs(1.0 / rx);
    float deltaDistZ = abs(1.0 / rz);

    int stepX;
    float sideDistX;
    if (rx < 0.0) {
        stepX = -1;
        sideDistX = (uCamPos.x - float(mapX)) * deltaDistX;
    } else {
        stepX = 1;
        sideDistX = (float(mapX) + 1.0 - uCamPos.x) * deltaDistX;
    }

    int stepZ;
    float sideDistZ;
    if (rz < 0.0) {
        stepZ = -1;
        sideDistZ = (uCamPos.z - float(mapZ)) * deltaDistZ;
    } else {
        stepZ = 1;
        sideDistZ = (float(mapZ) + 1.0 - uCamPos.z) * deltaDistZ;
    }

    int hitCell = 0;
    int side = 0;
    for (int step = 0; step < 96; step++) {
        if (sideDistX < sideDistZ) {
            sideDistX += deltaDistX;
            mapX += stepX;
            side = 0;
        } else {
            sideDistZ += deltaDistZ;
            mapZ += stepZ;
            side = 1;
        }
        int c = getCell(mapX, mapZ);
        if (c > 0) {
            hitCell = c;
            break;
        }
    }

    float tWall;
    if (hitCell > 0) {
        if (side == 0) {
            tWall = (float(mapX) - uCamPos.x + (1.0 - float(stepX)) * 0.5) / rx;
        } else {
            tWall = (float(mapZ) - uCamPos.z + (1.0 - float(stepZ)) * 0.5) / rz;
        }
        tWall = max(tWall, uNear);
    } else {
        tWall = uFar;
    }

    float hitY = uCamPos.y + rayDir.y * tWall;
    float tFinal = tWall;
    vec3 hitPos;
    vec3 normal;
    vec4 texCol;
    bool isExit = false;

    if (hitY < 0.0 && rayDir.y < -1e-5) {
        // Floor intersection
        tFinal = clamp(-uCamPos.y / rayDir.y, uNear, uFar);
        hitPos = uCamPos + rayDir * tFinal;
        normal = vec3(0.0, 1.0, 0.0);
        vec2 fuv = fract(hitPos.xz);
        texCol = texture(uTexFloor, fuv);
    } else if (hitY > uWallHeight && rayDir.y > 1e-5) {
        // Ceiling intersection
        tFinal = clamp((uWallHeight - uCamPos.y) / rayDir.y, uNear, uFar);
        hitPos = uCamPos + rayDir * tFinal;
        normal = vec3(0.0, -1.0, 0.0);
        vec2 cuv = fract(hitPos.xz);
        texCol = texture(uTexCeiling, cuv);
    } else {
        // Wall intersection
        tFinal = clamp(tWall, uNear, uFar);
        hitPos = uCamPos + rayDir * tFinal;
        normal = (side == 0) ? vec3(-float(stepX), 0.0, 0.0) : vec3(0.0, 0.0, -float(stepZ));
        float u = (side == 0) ? fract(hitPos.z) : fract(hitPos.x);
        float v = clamp(1.0 - (hitY / uWallHeight), 0.0, 1.0);
        if (hitCell == 1) {
            texCol = texture(uTexWall1, vec2(u, v));
        } else if (hitCell == 2) {
            texCol = texture(uTexWall2, vec2(u, v));
        } else if (hitCell == 3) {
            texCol = texture(uTexWall3, vec2(u, v));
        } else {
            texCol = texture(uTexExit, vec2(u, v));
            isExit = true;
        }
        // Subtle directional shading for depth perception
        if (side == 1 && !isExit) {
            texCol.rgb *= 0.88;
        }
    }

    vec3 finalRgb = computeLighting(hitPos, normal, texCol.rgb, isExit);

    // Subtle distance fog for dark atmospheric horror feel
    float fogFactor = clamp((tFinal - 14.0) / 26.0, 0.0, 0.88);
    if (!isExit) {
        finalRgb = mix(finalRgb, vec3(0.015, 0.015, 0.02), fogFactor);
    }

    out_Color = vec4(finalRgb, 1.0);

    // Write exact hardware depth matching 3D perspective projection
    float zNdc = ((uFar + uNear) * tFinal - 2.0 * uFar * uNear) / (tFinal * (uFar - uNear));
    gl_FragDepth = clamp(0.5 * zNdc + 0.5, 0.0, 1.0);
}
