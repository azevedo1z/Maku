// Five taps in a line (separable blur); uStep sets the direction and spacing.
attribute vec4 aPosition;
attribute vec2 aTexCoord;
uniform vec2 uStep;
varying vec2 vTap0;
varying vec2 vTap1;
varying vec2 vTap2;
varying vec2 vTap3;
varying vec2 vTap4;

void main() {
    gl_Position = aPosition;
    vTap0 = aTexCoord - 2.0 * uStep;
    vTap1 = aTexCoord - uStep;
    vTap2 = aTexCoord;
    vTap3 = aTexCoord + uStep;
    vTap4 = aTexCoord + 2.0 * uStep;
}
