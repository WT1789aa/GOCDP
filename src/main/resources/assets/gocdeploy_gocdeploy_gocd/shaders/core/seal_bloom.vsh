#version 150
in vec3 Position;
in vec4 Color;
in vec2 UV0;
out float intensity;
void main() {
    gl_Position = vec4(Position,1.0);
    intensity = UV0.x * Color.a;
}
