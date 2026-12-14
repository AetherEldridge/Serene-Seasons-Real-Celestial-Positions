# 光影兼容：标量、矢量与 RCP uniform

本文说明为什么“只给光影包一个 `sunAngle`”无法表达真实天文位置，以及本项目为光影包
提供的扩展接口，和修改 E-LITE 这类宽松许可证光影包的具体方式。

## 1. 结论

可以，而且不需要 EuphoriaPatcher 那种语法树补丁。建议分三层：

1. **优先使用 Iris/Oculus 已经有的矢量 uniform**：`sunPosition`、`moonPosition`、
   `shadowLightPosition`。它们本身是 `vec3`，足以表达方位角；本项目已经把它们改成
   真实方向。E-LITE 的太阳圆盘、天空渐变、光照、阴影已经在用这些值。
2. **用 `sunAngle` 表示“太阳有多高”**：本项目把 `getSkyAngle` 映射成与真实高度角
   对应的原版时间角，所以 `sunAngle` 仍然是正确的标量高度度量。E-LITE 里所有
   “按游戏刻判断白天/黑夜”的混合系数应改为读 `sunAngle`，这样极昼/极夜才会正确。
3. **补一个很小的 RCP 扩展**：星星需要整个天球旋转，单靠太阳方向不够。本项目注册
   一组 `rcp*` uniform，光影包声明即可读取；不需要修改 Iris，也不需要 AST。

不建议把方位角塞进 `shadowAngle`、`moonPhase` 这类已有标量：它们有各自的语义，
其它效果会跟着坏掉，而且补丁依然要改光影包。

## 2. 为什么一个标量不够

原版 / Iris 的 `sunAngle` 只描述太阳在“正东—天顶—正西”这个大圆上的位置：

```text
world = R_y(-90°) · R_z(sunPathRotation) · R_x(skyAngle · 360°) · (0, 1, 0)
```

一个标量只能给出这个圆上的一个点，无法同时给出高度角和方位角。`sunPathRotation`
是光影包在 `shaders.properties` 里写死的常数，也不能逐帧表示纬度或赤纬。

要完整描述太阳，至少需要两个自由度；要完整描述星空，还需要第三个自由度（绕太阳
方向的滚转）。所以：

- 太阳位置：`vec3`（或高度角 + 方位角两个标量）；
- 星空朝向：`mat3` / `mat4`（或天极 + 一个参考方向）。

## 3. 本项目提供的 RCP uniform

这些 uniform 由 `CommonUniformsMixin` 注册进每一个 Iris 程序。光影包只要声明同名
变量就能读取；不声明时完全无影响，旧光影包不需要改动。

坐标约定与 Minecraft 世界坐标一致：`+X` 正东、`+Y` 天顶、`+Z` 正南。

| uniform | 类型 | 含义 |
|---|---|---|
| `rcpEnabled` | `float` | `1`：本模组正在接管天空；`0`：应回退到原版逻辑 |
| `rcpSunDir` | `vec3` | 世界空间单位向量，指向真实太阳 |
| `rcpMoonDir` | `vec3` | 世界空间单位向量，指向月亮（当前与太阳对跖） |
| `rcpCelestialPole` | `vec3` | 世界空间单位向量，指向北天极；高度角等于纬度 |
| `rcpSkyRotation` | `mat4` | 世界空间 → 星图本地空间，即 `R_true⁻¹` |
| `rcpSunAltitude` | `float` | 太阳高度角，弧度，地平线以上为正 |
| `rcpSunAzimuth` | `float` | 太阳方位角，弧度，`0` 正北、`π/2` 正东 |

`rcpEnabled == 0` 时，矢量 uniform 是零向量、天极是 `(0, 1, 0)`、矩阵是单位矩阵、
角度是 `0`。光影包应当把 `rcpEnabled` 当作运行时开关，而不是假设这些值永远有效。

要让这套接口真正生效，需要把客户端配置里的 `shaderPackFallback` 设为 `false`
（默认是 `true`，表示检测到光影就完全交还原版）。设为 `false` 后本项目会同时改写
Oculus 的天体 uniform 和阴影相机；`rcpEnabled` 也只有在此时才是 `1`。

这些 uniform 只由 Oculus/Iris 注册，OptiFine 不提供；Voxy 等需要显式 uniform 列表
的渲染路径，还需要把用到的 `rcp*` 名称加进对应的 `voxy.json`。

### 3.1 太阳方向

```glsl
uniform float rcpEnabled;
uniform vec3 rcpSunDir;
uniform vec3 rcpMoonDir;

vec3 sunDir = rcpEnabled > 0.5
    ? rcpSunDir
    : normalize(mat3(gbufferModelViewInverse) * sunPosition);
```

`sunPosition` 是 eye space，`rcpSunDir` 是 world space。后者与相机朝向无关，适合
天空、雾、反射和屏幕空间效果。

### 3.2 星空

```glsl
uniform mat4 rcpSkyRotation;

// dir 是世界空间方向（E-LITE 的 reconstructWorldPosition 得到的就是世界空间）
vec3 celestialDir = mat3(rcpSkyRotation) * normalize(dir);
vec2 starUv = cubic_uv(celestialDir);
```

`rcpSkyRotation` 是“世界 → 本地”。本地空间中的星星不随时间漂移；太阳方向与这个
矩阵由同一个 `R_true` 导出，所以星星绕真实天极旋转，太阳也落在正确的位置。

### 3.3 高度角和方位角

```glsl
uniform float rcpSunAltitude;
uniform float rcpSunAzimuth;

float altitude = rcpSunAltitude; // 弧度
float azimuth  = rcpSunAzimuth;  // 弧度，0 = 正北，π/2 = 正东
vec3 dir = vec3(
    sin(azimuth) * cos(altitude),
    sin(altitude),
    -cos(azimuth) * cos(altitude)
);
```

`rcpSunAltitude` 与 `rcpSunDir.y` 的 `asin` 等价；提供标量只是方便只想要“高度”的
效果。请不要再用 `worldTime` 推算白天/黑夜，极昼/极夜会错。

## 4. 修改 E-LITE（LGPLv3）的具体位置

E-LITE 是 LGPLv3，允许修改和再分发；Complementary Unbound 的许可证不允许这种
“只加几行兼容代码”的 Modified Pack（要求外观明显不同、且必须有大量人工新增代码），
所以不要改 Complementary，改用 E-LITE 或自己写一个轻量包。

### 4.1 `shaders.properties`：让日夜混合跟随真实高度

E-LITE 的 `day_moment` 和 `light_mix` 目前由 `worldTime` 驱动。本项目的 `sunAngle`
在相位上与 `worldTime / 24000` 完全一致（0 日出、0.25 正午、0.5 日落、0.75 午夜），
只是把“游戏刻”换成了“真实高度角”。因此可以直接替换：

```properties
# 原来：
# variable.float.hour_world = worldTime * 0.001
# uniform.float.day_moment = hour_world * 0.04166666666666667

# 改为：
uniform.float.day_moment = sunAngle
```

`light_mix` 的阈值同样换成 `sunAngle`：

```properties
# 12485 / 24000 = 0.5202083...
# 13085 / 24000 = 0.5452083...
# 22915 / 24000 = 0.9547917...
# 23515 / 24000 = 0.9797917...
variable.float.light_mix_a = if((sunAngle >= 0.0 && sunAngle < 0.5202083) || sunAngle >= 0.9797917, 1.0, 0.0)
variable.float.light_mix_b = if(sunAngle >= 0.5202083 && sunAngle < 0.5452083, 1.0 - ((sunAngle - 0.5202083) * 40.0), 0.0)
variable.float.light_mix_c = 0.0
variable.float.light_mix_d = if(sunAngle >= 0.9547917 && sunAngle < 0.9797917, (sunAngle - 0.9547917) * 40.0, 0.0)
```

这两处改完，`day_mixer`、`night_mixer`、`day_vol_mixer`、`night_vol_mixer`、
`light_mix`、`dayNightMix` 全部自动跟随真实太阳高度。极昼时午夜仍是白天，极夜时
正午仍是黑夜，太阳/月亮光的切换也不再依赖游戏刻。

`src/voxy_uniforms_replace.glsl` 里还有一份给 Voxy 用的副本：

```glsl
float dayMomentV = sunAngle;
```

### 4.2 `lib/stars.glsl`：让星空绕真实天极

原代码用 `sunAngle` / `sunPathRotation` 手工旋转星空，只能复现原版大圆。改为：

```glsl
uniform float rcpEnabled;
uniform mat4 rcpSkyRotation;

vec3 dir = normalize(reconstructWorldPosition(gl_FragCoord.z, resolution));

if (rcpEnabled > 0.5) {
    // 世界 -> 星图本地；星星在本地空间固定
    dir = mat3(rcpSkyRotation) * dir;
} else {
    // 保留原来的原版回退路径（sunPathRotation / sunAngle）
}
```

`#ifdef THE_END` 的分支保持原样即可：`rcpEnabled` 只在主世界式天空为 `1`，末地
仍走原逻辑。

### 4.3 `lib/water*.glsl`：按真实高度选择太阳/月亮

原代码：

```glsl
vec3 astro_pos = worldTime > 13200 ? moonPosition : sunPosition;
```

在极昼/极夜会选错。改为：

```glsl
vec3 astro_pos = (rcpEnabled > 0.5)
    ? (rcpSunDir.y > 0.0 ? sunPosition : moonPosition)
    : (worldTime > 13200 ? moonPosition : sunPosition);
```

`water.glsl`、`water_dh.glsl`、`water_voxy.glsl` 都有类似的一行。

### 4.4 不需要改的地方

- `lib/round_sun.glsl`、`src/current_sky_color.glsl` 已经用 `sunPosition`，会自动
  跟随真实方向；
- `shadow_src_vertex.glsl` 用 `shadowLightPosition`，本项目已经把它改成真实方向，
  阴影相机也由 `ShadowMatricesMixin` 接管；
- `composite_vertex.glsl` / `solid_blocks_fragment.glsl` 的太阳/月亮混合已由
  `light_mix` 修正。

### 4.5 仍然依赖 `sunPathRotation` 的效果

`water.glsl` 的太阳反射、`day_blend.glsl` 的 `absSunRotation` 仍把
`sunPathRotation` 当作纬度/日轨倾角的近似。本项目为了把太阳放回真实位置，已经在
天空姿态里抵消了这次旋转，所以这些效果会与真实纬度不一致。它们不是“太阳位置”
本身的问题，可以后续用 `rcpCelestialPole` / `rcpSunDir` 逐步替换；优先级低于
昼夜混合和星空。

## 5. 许可证注意事项

- **E-LITE（LGPLv3）**：可以分发修改版，但必须保留版权声明和 LGPLv3 许可证文本，
  标明修改，并提供对应源码。不要把修改版改成 All Rights Reserved，也不要移除
  `Credits` 里的署名。
- **Complementary Unbound（Complementary License 1.7）**：允许 Modified Pack，但
  要求外观与原名包在包括白天主世界在内的多个场景明显不同，并且必须有大量人工新增
  代码；只改 `GetSunVector()` 的兼容补丁不满足这些条件。因此本项目不应分发
  Complementary 的修改版，最多提供“用户自行修改”的说明。
- 如果只想避免分发整包，可以只发布 `.patch` / 修改说明；用户在自己本地应用后形成
  的修改版仍受原许可证约束。

## 6. 为什么不建议 AST 补丁

EuphoriaPatcher 那类方案需要在运行时解析 GLSL、定位 `GetSunVector()` 之类的宏并
替换源码。它的问题是：

- 每个光影包、每个版本都要维护匹配规则；
- 许可证不允许分发修改版时，补丁工具本身也可能有争议；
- 出错时表现为编译失败或画面错乱，比“少几个效果”更难排查。

本项目的目标只是让整合包更有沉浸感，维护一个 E-LITE 分支（或一份补丁）成本更低，
而且可以把 `rcp*` uniform 的契约稳定下来，未来再考虑提交给上游或做成通用扩展。

## 7. 建议的落地顺序

1. 先只改 E-LITE 的 `day_moment` / `light_mix`，验证极昼极夜的颜色和光照；
2. 再改 `stars.glsl`，验证星空绕天极旋转；
3. 最后处理水面反射、Voxy 等次要路径；
4. 在整合包里固定 E-LITE 版本，并把补丁放在版本控制中，避免上游更新后失配。
