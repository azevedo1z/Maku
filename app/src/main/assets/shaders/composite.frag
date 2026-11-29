// Pass 6: combines image and glow, then adds grain, scanlines, vignette and the occasional glitch.
// This pass's output is what goes into photos and videos.
#ifdef GL_FRAGMENT_PRECISION_HIGH
precision highp float;
#else
precision mediump float;
#endif

#include "common.glsl"

uniform sampler2D uImage;
uniform sampler2D uBloom;
uniform float uSeed;
uniform float uGlitch;
uniform float uGlitchSeed;
varying vec2 vTexCoord;

const vec2 BASE_SIZE = vec2(BASE_WIDTH, BASE_HEIGHT);
// Spread the [0, 1) seeds across the hash input so consecutive frames get unrelated noise.
const float SEED_SCALE = 1000.0;
const float BAND_SALT = 97.0;
const float SHIFT_SALT = 13.0;
// Squared distance from the center to a corner in UV space, so the vignette reaches full strength there.
const float CORNER_DISTANCE_SQUARED = 0.5;

vec3 sampleImage(vec2 uv) {
    if (uGlitch <= 0.0) {
        return texture2D(uImage, uv).rgb;
    }
    float band = floor(uv.y * GLITCH_BANDS);
    float torn = step(1.0 - uGlitch * GLITCH_TEAR_CHANCE, hash12(vec2(band, uGlitchSeed * BAND_SALT)));
    uv.x += (hash12(vec2(uGlitchSeed * SHIFT_SALT, band)) - 0.5) * GLITCH_SHIFT * torn;
    vec2 split = vec2(GLITCH_SPLIT * uGlitch, 0.0);
    return vec3(
        texture2D(uImage, uv + split).r,
        texture2D(uImage, uv).g,
        texture2D(uImage, uv - split).b);
}

void main() {
    vec2 uv = vTexCoord;
    vec3 color = sampleImage(uv) + texture2D(uBloom, uv).rgb * BLOOM_INTENSITY;

    // Grain and scanlines follow the base grid (640x480), so a higher-resolution photo looks like
    // the viewfinder.
    vec2 cell = floor(uv * BASE_SIZE);
    color += (hash12(cell + uSeed * SEED_SCALE) - 0.5) * GRAIN_STRENGTH;
    color *= 1.0 - SCANLINE_STRENGTH * mod(cell.y, 2.0);

    vec2 centered = uv - 0.5;
    color *= 1.0 - VIGNETTE_STRENGTH * dot(centered, centered) / CORNER_DISTANCE_SQUARED;

    gl_FragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}
