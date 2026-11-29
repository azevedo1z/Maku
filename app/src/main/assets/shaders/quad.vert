// Full-screen quad. uFlipY = -1 flips the output vertically (used for photos, so glReadPixels
// returns the rows top first).
attribute vec4 aPosition;
attribute vec2 aTexCoord;
uniform float uFlipY;
varying vec2 vTexCoord;

void main() {
    gl_Position = vec4(aPosition.x, aPosition.y * uFlipY, 0.0, 1.0);
    vTexCoord = aTexCoord;
}
