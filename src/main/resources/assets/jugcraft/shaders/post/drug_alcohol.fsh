#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D InSampler;
layout(std140) uniform JugcraftDrugVisuals {
    vec4 Effect; // strength, blur, motion, double vision
    vec4 Look;   // time in seconds, warmth, vignette, reserved
    vec4 Clarity; // focus, energy, warm/cool tone, fatigue
    vec4 Warning; // strain severity, jitters, reserved, reserved
    vec4 Calm; // THC, opioid softness, Echo View, reserved
    vec4 Dream; // organic sight, crystalline resonance, Pattern Sight, Deep Reverie
    vec4 TrailA; // two recent directional afterimage offsets
    vec4 TrailB; // oldest offset, Clockwork glimpse strength, reserved
};
layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

vec3 sampleWorld(vec2 uv) {
    vec2 halfPixel = 0.5 / vec2(textureSize(InSampler, 0));
    return texture(InSampler, clamp(uv, halfPixel, vec2(1.0) - halfPixel)).rgb;
}
float lineArt(float distance, float width) {
    return 1.0 - smoothstep(width, width + 0.0018, abs(distance));
}
float segment(vec2 p, vec2 a, vec2 b) {
    vec2 v = b - a;
    return length(p - a - v * clamp(dot(p - a, v) / dot(v, v), 0.0, 1.0));
}
float edgeFill(float d) {
    return 1.0 - smoothstep(-0.001, 0.001, d);
}
// Peripheral prints share a fixed scale in screen heights. Leave the center clear.
// The fern grows from the bottom edge, with paired leaflets and a coiled tip.
vec3 fern(vec3 color, vec2 p, float amount) {
    if (p.x < -.15 || p.x > .19 || abs(p.y) > .51) return color;
    float breeze = Effect.z * sin(Look.x * .42 + p.y * 3.0);
    float u = p.x - .028 * breeze - .036 * sin(p.y * 8.0);
    float height = p.y + .28;
    float taper = 1.0 - smoothstep(.24,.40,height);
    float stem = lineArt(u,.0012) * step(height,.393);
    float row = floor((height + .40) / .079);
    float y = mod(height + .40,.079) - .022;
    float span = taper * (.076 + .021 * sin(2.0 * row));
    float t = abs(u) / max(span,.0001);
    float spread = max(0.0,4.0*t*(1.0-t));
    float mid = y - .038*t - .009*spread;
    float leaf = edgeFill(abs(mid)-.014*spread*taper) * step(t,1.0) * taper;
    float vein = lineArt(mid,.0008)*leaf;
    vec2 tip = vec2(u + .028,height - .393);
    float curl = lineArt(length(tip)-.028,.0013)*step(0.0,tip.y);
    curl = max(curl, lineArt(length(tip+vec2(.014,0))-.014,.0013)*step(tip.y,0.0));
    float seed = edgeFill(length(tip)-.004);
    color = mix(color,vec3(.54,.24,.77),leaf*amount*.50);
    color = mix(color,vec3(1.0,.73,.92),max(max(stem,curl),vein)*amount*.55);
    return mix(color,vec3(1.0,.91,.59),seed*amount*.74);
}

// Fine cut facets repeat like the points of a geode around an open view.
vec3 facets(vec3 color, vec2 p, float amount) {
    float band = floor((p.y+.6)/.177);
    vec2 q = vec2(p.x - .024 * cos(band*4.0), mod(p.y+.6,.177)-.0885);
    q.x += q.y*.25*sin(band*2.0);
    float cut = abs(q.x)/.038 + abs(q.y)/.078;
    float rim = lineArt((cut-1.0)*.035,.0011);
    float plane = step(cut,1.0);
    float seam = max(lineArt(q.x,.0009),lineArt(q.y+.4*q.x,.0009))*plane;
    vec3 tint = q.x*q.y>0.0 ? vec3(.09,.42,.39) : vec3(.32,.88,.76);
    color = mix(color,tint,plane*amount*.29);
    return mix(color,vec3(.76,1.0,.78),max(rim,seam)*amount*.63);
}

// A window into the Meridian. Only the side windows evaluate the clockwork.
// Coordinates are measured in screen heights, so the dial stays round on wide monitors.
float kite(vec2 q, vec2 span) {
    return edgeFill((abs(q.x) / span.x + abs(q.y) / span.y - 1.0) * min(span.x, span.y));
}
vec3 meridianWindow(vec3 world, vec2 p, float side, float strength) {
    if (strength < 0.001 || abs(p.x) > 0.23 || abs(p.y) > 0.36) return world;
    float travel = sin(Look.x * 0.29 + side * 0.8) * Effect.z;
    float swing = sin(Look.x * 1.32 + side) * Effect.z;
    float turn = Look.x * 0.39 * Effect.z * side;
    float arch = length(vec2(p.x, max(p.y - 0.105, 0.0))) - 0.173;
    float veil = smoothstep(-0.33, -0.19, p.y);
    vec3 ink = vec3(0.045, 0.033, 0.105);
    vec3 brass = vec3(1.0, 0.63, 0.21);
    vec3 pearl = vec3(0.74, 1.0, 0.91);
    vec3 teal = vec3(0.09, 0.52, 0.54);
    float rim = max(lineArt(arch,0.0017),lineArt(arch + 0.012,0.0008));
    vec3 color = mix(world,ink,0.52 * edgeFill(arch));
    color = mix(color,brass,rim);
    if (arch > -0.013) return mix(world,color,clamp(strength * veil,0.0,1.0));

    // The far dial moves in counterpoint to the nearer mask. Its teeth and hand
    // share a centre. A second, slower ring of hour marks remains visible in still mode.
    vec2 dial = p - vec2(0.011 * travel,0.107);
    float r = length(dial);
    float a = r < 0.0001 ? 0.0 : atan(dial.y,dial.x);
    float ticks = lineArt(r - 0.135,0.011) * step(0.74,cos(12.0*a));
    float teeth = lineArt(r - 0.111,0.009) * step(-0.12,cos(32.0*a + turn));
    float ring = max(lineArt(r - 0.145,0.001),lineArt(r - 0.105,0.002));
    float hand = lineArt(segment(dial,vec2(0.0),vec2(cos(turn*.13),sin(turn*.13))*.138),.001);
    color = mix(color,teal,max(teeth,ring)*.88);
    color = mix(color,brass,max(ticks,hand));
    vec2 chain = vec2(abs(p.x)-.131,p.y);
    float weight = -.12 + .034 * travel;
    color = mix(color,brass,max(lineArt(chain.x,.0007)*step(weight,p.y)*step(p.y,.08),
                kite(chain-vec2(0,weight),vec2(.009,.028))));

    vec2 q = p - vec2(-.012 * travel,0.024 + .006 * swing);
    vec2 m = vec2(abs(q.x),q.y);
    // Tapered overcoat, articulated shoulders and an open escapement.
    float coat = max(m.x-(.048-.19*m.y),m.y+.009);
    float lapel = segment(m,vec2(.065,-.041),vec2(.018,-.16));
    float shoulder = kite(m-vec2(.069,-.056),vec2(.048,.036));
    color = mix(color,ink,.95*max(shoulder,edgeFill(coat)));
    color = mix(color,brass,max(lineArt(coat,.0015),lineArt(lapel,.0017)));
    color = mix(color,teal,kite(m-vec2(.069,-.056),vec2(.033,.023)));
    color = mix(color,pearl,kite(m-vec2(.069,-.056),vec2(.011,.009)));
    vec2 bob = vec2(.041*swing,-.213+.006*abs(swing));
    color = mix(color,brass,lineArt(segment(q,vec2(0,-.083),bob),.002));
    color = mix(color,brass,kite(q-bob,vec2(.024,.039)));
    color = mix(color,ink,kite(q-bob,vec2(.016,.025)));
    color = mix(color,pearl,kite(q-bob,vec2(.007,.012)));

    // Long ears, pointed chin, split enamel face and a winding key crown.
    vec2 face = q - vec2(.006*travel,.063);
    vec2 f = vec2(abs(face.x),face.y);
    float ear = segment(f,vec2(.042,.003),vec2(.131,.081));
    float earWidth = clamp((.135-f.x)*.31,0.0,.025);
    color = mix(color,brass,edgeFill(ear-earWidth));
    color = mix(color,ink,edgeFill(ear-earWidth*.58-.0001));
    float key = min(abs(length(f-vec2(.019,.119))-.019)-.003,
                    max(f.x-.003,abs(f.y-.087)-.021));
    color = mix(color,brass,edgeFill(key));
    float mask = max(f.y-.069,max(f.x-.053,f.x*.97-f.y-.074));
    color = mix(color,ink,edgeFill(mask-.004));
    color = mix(color,brass,lineArt(mask,.002));
    color = mix(color,teal,edgeFill(mask+.009)*step(.006,f.x)*step(.019,f.y));
    float brow = segment(f,vec2(.006,.007),vec2(.046,.031));
    color = mix(color,brass,lineArt(brow,.0015));
    color = mix(color,brass,kite(vec2(f.x,f.y+.029),vec2(.009,.039)));
    color = mix(color,pearl,kite(vec2(f.x,f.y-.040),vec2(.009,.017)));
    vec2 eye = f-vec2(.026,-.003);
    eye.y -= .36*eye.x;
    color = mix(color,pearl,kite(eye,vec2(.016,.007)));
    color = mix(color,ink,kite(eye-vec2(.003*travel,0),vec2(.003,.006)));
    return mix(world,color,clamp(strength * veil,0.0,1.0));
}

void main() {
    vec2 centered = texCoord - 0.5;
    // Leave the target at the center clear. Distortion grows smoothly into the periphery.
    float edge = smoothstep(0.12, 0.62, length(centered));
    float strength = clamp(Effect.x, 0.0, 1.0);
    float angle = sin(Look.x * 0.73) * 0.014;
    mat2 turn = mat2(cos(angle), -sin(angle), sin(angle), cos(angle));
    vec2 sway = (turn * centered - centered + vec2(sin(Look.x * 0.91) * 0.004, cos(Look.x * 0.67) * 0.002)) * edge;
    vec2 uv = texCoord + sway * strength * Effect.z;
    // Jitters stay at the edges and never move the camera or aiming ray.
    uv += vec2(sin(Look.x * 9.1), sin(Look.x * 7.7 + 1.3)) * 0.0012 * edge * Warning.y * Effect.z;
    uv += centered * sin(Look.x * 0.52) * 0.004 * Calm.z * Effect.z * edge;
    vec2 organic = vec2(sin(texCoord.y * 10.0 + Look.x * 0.63), cos(texCoord.x * 9.0 - Look.x * 0.51));
    uv += organic * 0.0035 * Dream.x * Effect.z * edge;
    vec3 color = sampleWorld(uv);
    if (max(Dream.z, Dream.w) > 0.0 && Effect.z > 0.0 && Effect.w > 0.0) {
        float movement = length(TrailA.xy) + length(TrailA.zw) + length(TrailB.xy);
        if (movement > 0.00001) {
            vec3 afterimage = sampleWorld(uv + TrailA.xy) * 0.5 + sampleWorld(uv + TrailA.zw) * 0.3 + sampleWorld(uv + TrailB.xy) * 0.2;
            color = mix(color, afterimage, edge * max(Dream.z * 0.25, Dream.w * 0.30) * Effect.z * Effect.w);
        }
    }
    float haze = max(max(strength, Warning.x * 0.60), max(Calm.y * 0.65, Calm.x * 0.20));
    vec2 radius = vec2(0.0030, 0.0045) * edge * haze * Effect.y;
    if (Effect.y > 0.0 && haze > 0.0) {
        vec3 soft = (sampleWorld(uv + vec2(radius.x, 0)) + sampleWorld(uv - vec2(radius.x, 0))
                   + sampleWorld(uv + vec2(0, radius.y)) + sampleWorld(uv - vec2(0, radius.y))) * 0.25;
        color = mix(color, soft, min(0.70, edge * haze * Effect.y));
    }
    if (Effect.w > 0.0 && strength > 0.0) {
        // Symmetric ghosting, no previous-frame history or unbounded trails.
        vec2 ghost = vec2(0.012, 0.003) * strength * Effect.w * edge;
        vec3 doubled = (sampleWorld(uv + ghost) + sampleWorld(uv - ghost)) * 0.5;
        color = mix(color, doubled, min(0.48, edge * strength * Effect.w));
    }
    color *= mix(vec3(1.0), vec3(1.0, 0.97, 0.90), strength * Look.y * 8.0);
    color *= 1.0 - edge * edge * strength * Look.z;
    // Restrained contrast and tone: no hidden information, night-vision gain or FOV changes.
    color = clamp((color - 0.5) * (1.0 + Clarity.x * 0.12) + 0.5, 0.0, 1.0);
    color *= vec3(1.0 + Clarity.z * 0.018, 1.0, 1.0 - Clarity.z * 0.025);
    color *= 1.0 - edge * edge * Clarity.y * 0.22;
    float grey = dot(color, vec3(0.2126, 0.7152, 0.0722));
    color = mix(color, vec3(grey), Clarity.w * 0.35);
    // Warm botanical color, quiet opioid edges, and a cool detached scouting view.
    vec3 botanical = mix(vec3(grey), color, 1.0 + Calm.x * 0.10);
    color = mix(color, botanical * vec3(1.025, 1.012, 0.975), Calm.x * 0.45);
    color = mix(color, vec3(grey) * vec3(0.98, 1.0, 1.025), Calm.y * 0.20);
    color *= 1.0 - edge * edge * Calm.y * 0.18;
    if (Calm.z > 0.0) {
        vec2 separation = vec2(0.003, 0.001) * Calm.z * Effect.w * edge;
        vec3 echoColor = vec3(sampleWorld(uv + separation).r, color.g, sampleWorld(uv - separation).b);
        color = mix(color, echoColor, Calm.z * 0.28);
        color = mix(color, vec3(grey) * vec3(0.88, 1.025, 1.12), Calm.z * 0.22);
        color = mix(color, vec3(0.28, 0.60, 0.66), edge * edge * Calm.z * 0.08);
    }
    // Organic violet warmth and a restrained six-fold peripheral crystal motif.
    color *= vec3(1.0 + Dream.x * 0.028, 1.0 - Dream.x * 0.012, 1.0 + Dream.x * 0.038);
    vec2 aspect = vec2(float(textureSize(InSampler, 0).x) / float(textureSize(InSampler, 0).y), 1.0);
    vec2 p = centered * aspect;
    if (max(Dream.x,Dream.y)>0.0 && abs(centered.x)>.28) {
        float border = smoothstep(.28,.40,abs(centered.x));
        vec2 side = vec2(.445*aspect.x-abs(p.x),p.y);
        if (Dream.x>0.0) color=fern(color,side,border*Dream.x);
        if (Dream.y>0.0) {
            float pulse=mix(1.0,.85+.15*sin(Look.x*.85),Effect.z);
            color=facets(color,side,border*Dream.y*pulse);
        }
    }
    color *= vec3(1.0 + Dream.y * 0.012, 1.0 + Dream.y * 0.022, 1.0 - Dream.y * 0.012);
    if (max(Dream.z, Dream.w) > 0.0) {
        float r = length(p);
        float a = r > 0.0001 ? atan(p.y, p.x) : 0.0;
        float drift = sin(Look.x * 0.23) * 0.10 * Effect.z;
        if (Dream.z > 0.0) {
            // Two interwoven sets of six petals, with pearls at the crossings.
            float petal = cos(a * 6.0 + drift);
            float band = (r + .055*petal) * 5.0;
            float crossBand = (r - .055*petal) * 5.0;
            float first = lineArt(fract(band)-.5,.009);
            float second = lineArt(fract(crossBand)-.5,.009);
            float pearl = kite(vec2(fract(band),fract(crossBand))-.5,vec2(.059));
            float ink = smoothstep(.12,.39,abs(centered.x))*Dream.z;
            color=mix(color,vec3(.48,.12,.61),first*ink*.53);
            color=mix(color,vec3(.99,.46,.76),second*ink*.57);
            color=mix(color,vec3(.92,1.0,.78),pearl*ink*.68);
        }
        color *= vec3(1.0 + Dream.z * 0.025, 1.0 + Dream.w * 0.018, 1.0 + max(Dream.z, Dream.w) * 0.03);
        if (Dream.w > 0.0) {
            float star = lineArt(r - (0.36 + 0.055 * cos(a * 8.0 - drift)), 0.0025);
            float innerStar = lineArt(r - (0.26 + 0.035 * cos(a * 8.0 + drift)), 0.002);
            color = mix(color, vec3(0.48, 0.80, 0.86), max(star, innerStar) * edge * Dream.w * 0.30);
            // The far edges share a mirrored window. Keep the centre fifth clear even on tall screens.
            float side = centered.x < 0.0 ? -1.0 : 1.0;
            float fit = min(1.0, aspect.x * .86);
            vec2 q = vec2(abs(p.x) - .357 * aspect.x, p.y - .015) / fit;
            float glimpse = clamp(TrailB.z * 1.24, 0.0, .82) * smoothstep(.12, .23, abs(centered.x));
            color = meridianWindow(color, q, side, glimpse);
        }
    }
    // Four-second peripheral breathing becomes a static rim with Reduced Motion / sway at zero.
    float breath = mix(1.0, 0.86 + 0.14 * sin(Look.x * 1.57), Effect.z);
    vec3 warningColor = mix(vec3(0.76, 0.43, 0.10), vec3(0.65, 0.08, 0.055), Warning.x);
    color = mix(color, warningColor, edge * edge * Warning.x * 0.22 * breath);
    fragColor = vec4(color, 1.0);
}
