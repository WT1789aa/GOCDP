#version 150
in vec3 Position;
in vec4 Color;
in vec2 UV0;
out vec2 uv;
out float strength;
void main(){
    uv=UV0;
    strength=Color.a;
    gl_Position=vec4(Position,1.0);
}
