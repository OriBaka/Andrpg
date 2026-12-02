package com.andrpg.game.render

/**
 * Chương trình vẽ (shader) dùng chung cho mọi thứ trong game: lưới chunk, mặt trời,
 * vết nứt và biểu tượng khối.
 *
 * Mỗi đỉnh có: vị trí (a_position), tọa độ texture (a_texCoord0), màu (a_color).
 * Shader cộng thêm u_offset (vị trí chunk) và phủ sương mù theo khoảng cách.
 */
object VoxelShader {

    const val VERTEX = """
        attribute vec3 a_position;
        attribute vec2 a_texCoord0;
        attribute vec4 a_color;

        uniform mat4 u_projView;
        uniform vec3 u_offset;
        uniform float u_scale;
        uniform vec3 u_camPos;
        uniform float u_fogNear;
        uniform float u_fogFar;

        varying vec2 v_uv;
        varying vec4 v_color;
        varying float v_fog;

        void main() {
            vec3 world = a_position * u_scale + u_offset;
            v_uv = a_texCoord0;
            v_color = a_color;
            v_fog = clamp((distance(world, u_camPos) - u_fogNear) / (u_fogFar - u_fogNear), 0.0, 1.0);
            gl_Position = u_projView * vec4(world, 1.0);
        }
    """

    const val FRAGMENT = """
        #ifdef GL_ES
        precision mediump float;
        #endif

        varying vec2 v_uv;
        varying vec4 v_color;
        varying float v_fog;

        uniform sampler2D u_texture;
        uniform vec3 u_skyColor;
        uniform vec3 u_light;
        uniform float u_alphaTest;

        void main() {
            vec4 tex = texture2D(u_texture, v_uv);
            if (tex.a < u_alphaTest) discard;
            vec3 color = tex.rgb * v_color.rgb * u_light;
            color = mix(color, u_skyColor, v_fog);
            gl_FragColor = vec4(color, tex.a * v_color.a);
        }
    """
}
