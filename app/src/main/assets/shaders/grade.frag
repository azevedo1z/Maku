#extension GL_OES_EGL_image_external : require
// Pass 1: reads the camera frame, smears chroma sideways (like DV tape) and applies the color grade
// of the reference frames: washed out, lifted blacks, cyan shadows, warm highlights, saturated blues.
precision mediump float;

#include "common.glsl"

uniform samplerExternalOES uTexture;
varying vec2 vCenter;
varying vec2 vLeft;
varying vec2 vRight;

void main() {
    vec3 center = texture2D(uTexture, vCenter).rgb;
    vec3 smeared = (texture2D(uTexture, vLeft).rgb + center + texture2D(uTexture, vRight).rgb) / 3.0;
    // Sharp luma from the center tap, blurred chroma from all three.
    vec3 color = smeared + (dot(center, LUMA) - dot(smeared, LUMA));

    color *= EXPOSURE;
    color = mix(vec3(BLACK_LIFT), vec3(1.0), color);
    color = (color - 0.5) * CONTRAST + 0.5;

    float tone = clamp(dot(color, LUMA), 0.0, 1.0);
    float shadow = 1.0 - tone;
    color += SHADOW_TINT * shadow * shadow;
    color += HIGHLIGHT_TINT * tone * tone;

    float blueness = clamp(color.b - max(color.r, color.g), 0.0, 1.0);
    color = mix(vec3(dot(color, LUMA)), color, SATURATION + blueness * BLUE_BOOST);

    gl_FragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}
