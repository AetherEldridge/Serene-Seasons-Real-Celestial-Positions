> Machine-translated or AI-written, some words might not match the in-game terminology.

<div align="center">

![img](img.png)

## SS:RCP - Tutorial

![Minecraft](https://img.shields.io/badge/Minecraft-1.20.1-green)
![Loader](https://img.shields.io/badge/Forge-47.4.20-orange)
![License](https://img.shields.io/badge/License-LGPLv3+-yellow)
![Serene Seasons](https://img.shields.io/badge/Serene%20Seasons-9+-lime)
![Oculus](https://img.shields.io/badge/Oculus-1.7+-magenta)

[单击此处以中文阅读](tutorial-zh_cn.md)

</div>

---

<div align="center">

## Configures

</div>

### Common Config

Astronomical Rules Configuration.

```toml
[celestial]
```

These values affect both the client's sky rendering and the server's brightness and mob spawning.

<details>
<summary>Master Switch</summary>

This is the master switch of the mod. The value is boolean, indicating whether to calculate the position and brightness
of the sun and moon based on real astronomical rules.

```toml
enabled = true
```

When the value is `false`, the entire mod is turned off, as if it were removed.

</details>

<details>
<summary>Latitude Source</summary>

This determines how the current latitude should be calculated, the value is an enum.

```toml
latitudeMode = "FIXED"
```

Possible values:

- `FIXED`: The latitude is fixed across the entire map and never changes;
- `WORLD_Z`: Latitude changes with the world's Z coordinate.

</details>

<details>
<summary>Latitude Value</summary>

This only takes effect when `latitudeMode` is `FIXED`, and the value is a float.

```toml
fixedLatitude = 85.0
```

The range is `[-90.0, 90.0]`, positive values are the northern hemisphere, negative values are the southern hemisphere.

</details>

<details>
<summary>Latitude Width</summary>

This only takes effect when `latitudeMode` is `WORLD_Z`, and the value is a float.

```toml
blocksPerDegree = 1000.0
```

The range is `[1.0, 1e6]`. The larger the value, the more noticeable the visual change.

</details>

<details>
<summary>Axial Tilt</summary>

It represents the tilt of the rotation axis and is given as a floating-point number.

```toml
axialTilt = 23.4393
```

The value ranges from `[-180.0, 180.0]`. The closer the number is to `0`, the smaller the seasonal changes in the sky,
making differences less noticeable; the closer the absolute value is to `90.0`, the larger the area experiencing polar
day and night.

</details>

<details>
<summary>Season Phase Offset</summary>

Used to align the sky's state with the seasonal progress in the Serene Seasons mod, also represented as a floating-point
number.

```toml
seasonPhaseOffset = 0.25
```

If this is set, it means that when the moment in the year is `0`, it’s the vernal equinox. If you think the middle of
`mid_spring` should represent the vernal equinox, you can adjust it to `0.125`.

Value ranges from `[-1.0, 1.0]`:
`0` means the cycle starts at the winter solstice
`0.25` means the cycle starts at the vernal equinox
`0.5` means the cycle starts at the summer solstice
`0.75` means the cycle starts at the autumnal equinox

</details>

### Client Configuration

Light and shadow package related settings.

```toml
[shaders]
```

These values only affect the client's visual performance.

<details>
<summary>Original render rollback</summary>

When Oculus/Iris is detected using the light and shadow pack, whether the render should fall back to vanilla.

```toml
shaderPackFallback = true
```

The light pack has its own set of solar position and illumination calculations. When taking over sky poses, you must
simultaneously rewrite Oculus's celestial `uniform` and shadow cameras,
Otherwise, the sun will not match the shadow or lighting. If this option is disabled, the module will take over both
locations simultaneously;

However, using only sunAngle to reverse the direction of the sun still allows the light and shadow packet to move along
its own great circle.

Only when `false` is there a prerequisite for the lighting and shadows to achieve effects that match the server's actual
logic.

> Actually, this configuration is basically useless now, but I couldn't delete it after hours of tangle,
> so I kept this garbage here.

</details>

<details>
<summary>Automatically installs built-in light and shadow packs</summary>

This module includes built-in lighting and shadow effects adapted to the mod, E-LITE Shaders.

```toml
autoInstallBuiltInShader = false
```

If it is `true`, then each time the module configuration is loaded, the module JAR extracts a light pack from inside and
places it in the `shaderpacks/` directory.

</details>

---

<div align="center">

## Uniform Variables

</div>

> Tip:
> If you're not a developer, or you're not really into designing lighting and shadows, then you don't need to keep
> reading.

> Also:
> I'm not very skilled with OpenGL either, I can only say I'm still learning, so it might not meet the needs of tech
> enthusiasts.

### The Sun Direction in Shader Packs Lacks Degrees of Freedom

Oculus, Iris, or the vanilla `sunAngle` variable only describe the sun's position along the big circle from
"East—Zenith—West":

```text
world = R_y(-90°) · R_z(sunPathRotation) · R_x(skyAngle · 360°) · (0, 1, 0)
```

A single scalar can only give you one point on this circle, and can't specify both altitude and azimuth.
`sunPathRotation` is a constant hard-coded in the shader pack's `shaders.properties`, and it also can't represent
latitude or declination per frame. To fully describe the sun, at least two degrees of freedom are needed; to fully
describe the starry sky, a third degree of freedom (roll around the sun direction) is also needed. So:

- Sun position: `vec3` (or two scalars for altitude and azimuth);
- Starry sky orientation: `mat3` / `mat4` (or celestial pole and a reference direction).

### Unified Variables Provided by This Project

These unified variables are registered into every Iris program via `CommonUniformsMixin`. Any shader pack can read them
just by declaring variables with the same name; if you don't declare them, it won't affect anything at all. Old shader
packs don't need to be changed.

The coordinate system follows Minecraft's world coordinates: `+X` is east, `+Y` is up, and `+Z` is south.

| Unified Variable   | Type    | Meaning                                                                                     |
|--------------------|---------|---------------------------------------------------------------------------------------------|
| `rcpEnabled`       | `float` | `1`: this mod is currently controlling the sky; <br/>`0`: fall back to the default behavior |
| `rcpSunDir`        | `vec3`  | World-space unit vector pointing to the real sun                                            |
| `rcpMoonDir`       | `vec3`  | World-space unit vector pointing to the moon (currently opposite the sun)                   |
| `rcpCelestialPole` | `vec3`  | World-space unit vector pointing to the north celestial pole; elevation equals the latitude |
| `rcpSkyRotation`   | `mat4`  | World-space → star map local space, i.e., `R_true^-1`                                       |
| `rcpSunAltitude`   | `float` | Sun altitude in radians, positive above the horizon                                         |
| `rcpSunAzimuth`    | `float` | Sun azimuth in radians, `0` is true north, `π/2` is east                                    |

When `rcpEnabled == 0`, the vector uniform variables are zero vectors, the celestial pole is `(0, 1, 0)`, the matrix is
an identity matrix, and the angle is `0`.

The shader pack should treat `rcpEnabled` as a runtime switch, not assume these values are always valid. To make this
interface actually work, you need to set `shaderPackFallback` in the client config to `false` (see above).

After setting it to `false`, this project will simultaneously rewrite Oculus's celestial uniform variables and the
shadow camera; `rcpEnabled` will only be `1` then.

These uniform variables are only registered by Oculus/Iris, OptiFine doesn’t provide them; rendering paths like Voxy,
which need an explicit list of uniforms, will also need the `rcp*` names added to the corresponding `voxy.json`. But
currently, this mod only runs on the Forge loader, so we don’t consider this for now.

Using E-LITE as an example:

#### Sun Direction

```glsl
uniform float rcpEnabled;
uniform vec3 rcpSunDir;
uniform vec3 rcpMoonDir;
vec3 sunDir = rcpEnabled > 0.5 ? rcpSunDir : normalize(mat3(gbufferModelViewInverse) * sunPosition);
```

`sunPosition` is in eye space, while `rcpSunDir` is in world space. The latter doesn't depend on the camera orientation,
making it suitable for sky, fog, reflections, and screen-space effects.

#### Starry Sky

```glsl
uniform mat4 rcpSkyRotation;
vec3 celestialDir = mat3(rcpSkyRotation) * normalize(dir);
vec2 starUv = cubic_uv(celestialDir);
```

`rcpSkyRotation` is "world → local". Stars in local space don't drift over time; the sun's direction comes from the same
`R_true` that this matrix is derived from, so the stars rotate around the true celestial pole, and the sun ends up in
the correct position.

#### Altitude and Azimuth Angles

```glsl
uniform float rcpSunAltitude;
uniform float rcpSunAzimuth;
float altitude = rcpSunAltitude; // in radians
float azimuth = rcpSunAzimuth; // in radians, 0 = due north, π/2 = due east
vec3 dir = vec3(sin(azimuth) * cos(altitude), sin(altitude), -cos(azimuth) * cos(altitude));
```

`rcpSunAltitude` is equivalent to `asin` of `rcpSunDir.y`; providing it as a scalar is just convenient if you only want
the "altitude" effect. You shouldn’t use `worldTime` to infer day/night, or it might be wrong during polar day/night.

> More content not yet completed

<style>
    details {
        background-color: #333333;
        margin: 1em 0.5em;
        padding: 0.3em 1em;
    }
</style>
