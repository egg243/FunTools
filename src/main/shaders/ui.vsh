void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    vertexColor = Color;
    texCoord = UV0;
    localPos = UV3;
    // shape: половина ширины, половина высоты, радиус, параметр (толщина или размытие)
    shape = vec4(vec2(UV2), float(UV1.y), float(UV1.x >> 3)) / 8.0;
    mode = UV1.x & 7;
}
