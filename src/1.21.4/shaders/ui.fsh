#version 150

uniform vec4 ColorModulator;

uniform sampler2D Sampler0;

in vec4 vertexColor;
in vec2 texCoord;
in vec2 localPos;
flat in vec4 shape;
flat in int mode;

out vec4 fragColor;

