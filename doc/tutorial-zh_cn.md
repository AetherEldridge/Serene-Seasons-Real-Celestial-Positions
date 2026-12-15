> 机器翻译或 AI 编写，部分词汇可能不符合游戏内表述。

<div align="center">

![img](img.png)

## 静谧四季：倾轴观天——教程

![Minecraft](https://img.shields.io/badge/Minecraft-1.20.1-green)
![Loader](https://img.shields.io/badge/Forge-47.4.20-orange)
![License](https://img.shields.io/badge/License-LGPLv3+-yellow)
![Serene Seasons](https://img.shields.io/badge/Serene%20Seasons-9+-lime)
![Oculus](https://img.shields.io/badge/Oculus-1.7+-magenta)

[Click to read in English.](tutorial-en_us.md)

</div>

---

<div align="center">

## 配置

</div>

### 通用配置

天文规律配置。

```toml
[celestial]
```

这些值同时影响客户端的天空渲染和服务端的亮度、生物生成。

<details>
<summary>总开关</summary>

此项为模组的总开关，值为布尔，表示是否用真实的天文规律计算太阳和月亮的位置与亮度。

```toml
enabled = true
```

当值为 `false` 时，整个模组功能全部关闭，就像是移除了一样。

</details>

<details>
<summary>纬度来源</summary>

此项决定当前纬度应该如何计算，值为枚举。

```toml
latitudeMode = "FIXED"
```

仅可取值：

- `FIXED`：纬度全图固定，始终不变；
- `WORLD_Z`：纬度随着世界 Z 坐标改变。

</details>

<details>
<summary>纬度值</summary>

它只在 `latitudeMode` 为 `FIXED` 时生效，值为浮点数。

```toml
fixedLatitude = 85.0
```

取值为 `[-90.0,90.0]`，正值为北半球，负值为南半球。

</details>


<details>
<summary>纬度宽度</summary>

它只在 `latitudeMode` 为 `WORLD_Z` 时生效，值为浮点数。

```toml
blocksPerDegree = 1000.0
```

取值为 `[1.0,1e6]`，数值越大，视觉变化越明显。

</details>

<details>
<summary>地轴倾角</summary>

它表示自转轴倾角，值为浮点数。

```toml
axialTilt = 23.4393
```

取值为 `[-180.0,180.0]`，数值越接近 `0`，一年四季天球变化越小，差异越不明显；数值的绝对值越接近 `90.0`，极昼极夜的范围越大。

</details>


<details>
<summary>进度偏移</summary>

用于将天球状态对齐 Serene Seasons 模组的季节进度，值为浮点数。

```toml
seasonPhaseOffset = 0.25
```

如果此时表示当一年中的时刻是 `0` 时，当前是春分。
如果你认为 `mid_spring` 的中间时刻才应该是春分，就可以将其调整为 `0.125`。

取值为 `[-1.0,1.0]`：
`0` 表示周期从冬至开始
`0.25` 表示周期从春分开始
`0.5` 表示周期从夏至开始
`0.75` 表示周期从秋分开始

</details>

### 客户端配置

光影包相关设置。

```toml
[shaders]
```

这些值只影响客户端的画面表现。

<details>
<summary>原版渲染回滚</summary>

检测到 Oculus / Iris 正在使用光影包时，是否要交还原版渲染。

```toml
shaderPackFallback = true
```

光影包有自己的一套太阳位置与光照计算，接管天空姿态时必须同时改写 Oculus 的天体 `uniform` 和阴影相机，
否则可见太阳会与阴影、光照不一致。关闭这个选项后本模组会一并接管那两处；

但只用 sunAngle 反推太阳方向的光影包仍然只能沿着光影包自己的大圆运动。

仅在 `false` 时，具备光影获得符合服务端逻辑实际的效果的前提。

> 其实这个配置已经没什么用了，但是我硬是改了大半天删不掉，所以这个保留了，屎山代码这一块。

</details>

<details>
<summary>自动安装内置光影包</summary>

此模组内置了对此模组进行了适配的光影，E-LITE Shaders。

```toml
autoInstallBuiltInShader = false
```

如果是 `true`，那么每次加载模组配置时，模组 JAR 会从内部提取一个光影包放入 `shaderpacks/` 目录下。

</details>

---

<div align="center">

## 统一变量

</div>

> 提示：
> 如果你不是开发者，或者你并不那么喜欢设计光影，那么你已经不需要继续读下去了。

> 另外：
> 我也对 OpenGL 并不非常熟练，只能说尚在学习，可能不能满足技术玩家的需求。

### 光影包的太阳方向的自由度需求不够

Oculus， Iris 或原版的 `sunAngle` 变量只描述太阳在“正东—天顶—正西”这个大圆上的位置：

```text
world = R_y(-90°) · R_z(sunPathRotation) · R_x(skyAngle · 360°) · (0, 1, 0)
```

一个标量只能给出这个圆上的一个点，无法同时给出高度角和方位角。`sunPathRotation`
是光影包在 `shaders.properties` 里写死的常数，也不能逐帧表示纬度或赤纬。
要完整描述太阳，至少需要两个自由度；要完整描述星空，还需要第三个自由度（绕太阳
方向的滚转）。所以：

- 太阳位置：`vec3`（或高度角 + 方位角两个标量）；
- 星空朝向：`mat3` / `mat4`（或天极 + 一个参考方向）。

### 本项目提供的统一变量

这些统一变量由 `CommonUniformsMixin` 注册进每一个 Iris 程序。光影包只要声明同名
变量就能读取；不声明时完全无影响，旧光影包不需要改动。
坐标约定与 Minecraft 世界坐标一致：`+X` 正东、`+Y` 天顶、`+Z` 正南。

| 统一变量               | 类型      | 含义                         |
|--------------------|---------|----------------------------|
| `rcpEnabled`       | `float` | `1`：本模组正在接管天空；`0`：应回退到原版逻辑 |
| `rcpSunDir`        | `vec3`  | 世界空间单位向量，指向真实太阳            |
| `rcpMoonDir`       | `vec3`  | 世界空间单位向量，指向月亮（当前与太阳对跖）     |
| `rcpCelestialPole` | `vec3`  | 世界空间单位向量，指向北天极；高度角等于纬度     |
| `rcpSkyRotation`   | `mat4`  | 世界空间 → 星图本地空间，即 `R_true⁻¹` |
| `rcpSunAltitude`   | `float` | 太阳高度角，弧度，地平线以上为正           |
| `rcpSunAzimuth`    | `float` | 太阳方位角，弧度，`0` 正北、`π/2` 正东   |

`rcpEnabled == 0` 时，矢量统一变量是零向量、天极是 `(0, 1, 0)`、矩阵是单位矩阵、角度是 `0`。
光影包应当把 `rcpEnabled` 当作运行时开关，而不是假设这些值永远有效。
要让这套接口真正生效，需要把客户端配置里的 `shaderPackFallback` 设为 `false`（见上文）。

设为 `false` 后本项目会同时改写 Oculus 的天体统一变量和阴影相机；`rcpEnabled` 也只有在此时才是 `1`。

这些统一变量只由 Oculus/Iris 注册，OptiFine 不提供；Voxy 等需要显式统一变量列表的渲染路径，
还需要把用到的 `rcp*` 名称加进对应的 `voxy.json`，但目前此模组目前只在 Forge 加载器上运行，因而这些暂不考虑。

以 E-LITE 举例：

#### 太阳方向

```glsl
uniform float rcpEnabled;
uniform vec3 rcpSunDir;
uniform vec3 rcpMoonDir;
vec3 sunDir = rcpEnabled > 0.5 ? rcpSunDir : normalize( mat3( gbufferModelViewInverse ) * sunPosition );
```

`sunPosition` 是 eye space，`rcpSunDir` 是 world space。后者与相机朝向无关，适合
天空、雾、反射和屏幕空间效果。

#### 星空

```glsl
uniform mat4 rcpSkyRotation;
vec3 celestialDir = mat3( rcpSkyRotation ) * normalize( dir ) ;
vec2 starUv = cubic_uv( celestialDir );
```

`rcpSkyRotation` 是“世界 → 本地”。本地空间中的星星不随时间漂移；太阳方向与这个
矩阵由同一个 `R_true` 导出，所以星星绕真实天极旋转，太阳也落在正确的位置。

#### 高度角和方位角

```glsl
uniform float rcpSunAltitude;
uniform float rcpSunAzimuth;
float altitude = rcpSunAltitude; // 弧度
float azimuth = rcpSunAzimuth; // 弧度，0 = 正北，π/2 = 正东
vec3 dir = vec3( sin( azimuth ) * cos( altitude ), sin( altitude ), -cos( azimuth ) * cos( altitude ) );
```

`rcpSunAltitude` 与 `rcpSunDir.y` 的 `asin` 等价；提供标量只是方便只想要“高度”的效果。不应当使用 `worldTime` 推算白天/黑夜，否则极昼/极夜可能出错。

> 更多内容暂未完成

<style>
    details {
        background-color: #333333;
        margin: 1em 0.5em;
        padding: 0.3em 1em;
    }
</style>
