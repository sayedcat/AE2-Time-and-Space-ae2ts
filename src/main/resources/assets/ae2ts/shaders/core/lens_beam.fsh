#version 150
uniform vec4 ColorModulator;
in vec4 fieldColor;
out vec4 fragColor;
void main(){
    vec4 color=fieldColor*ColorModulator;
    if(color.a<.001)discard;
    fragColor=color;
}
