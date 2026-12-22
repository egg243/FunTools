#version 150

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in ivec2 UV2;
in vec2 UV3;

out vec4 vertexColor;
out vec2 texCoord;
out vec2 localPos;
flat out vec4 shape;
flat out int mode;

