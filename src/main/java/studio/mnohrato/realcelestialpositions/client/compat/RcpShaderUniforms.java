/*
 * Copyright (C) 2026 Aether Eldridge <https://github.com/AetherEldridge>
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package studio.mnohrato.realcelestialpositions.client.compat;

import net.irisshaders.iris.uniforms.CapturedRenderingState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import studio.mnohrato.realcelestialpositions.client.ClientSkyTimeMapper;
import studio.mnohrato.realcelestialpositions.client.RealCelestialRotation;

/// ### 提供给光影包的天文 uniform（RCP 扩展）
///
/// 原版 / Iris 只保证 `sunAngle` 这类标量 uniform，而 `sunPosition` 虽然是 `vec3`，
/// 它的坐标空间是 **eye space**，并且只描述太阳这一个方向。一个完整的天球还需要：
///
/// - 太阳在世界空间中的方向（与相机朝向无关）；
/// - 月亮方向；
/// - 天极方向；
/// - 整个天球从「世界空间」到「星图本地空间」的旋转，星星才能绕真实天极旋转，
///   而不是绕太阳或原版固定的 Z 轴旋转。
///
/// 这些值由 {@link CommonUniformsMixin} 注册到每一个 Iris 着色器程序。光影包只要
/// 声明同名 uniform 就能读取；没有声明时 Iris 会忽略它们，不会影响旧光影包。
///
/// `rcpEnabled == 0` 时各字段的取值是：太阳/月亮方向为零向量，天极为 `(0, 1, 0)`，
/// 旋转为单位矩阵，角度为 `0`。光影包应先用 `rcpEnabled` 判断，再决定是否使用这些值。
///
/// #### 坐标约定
///
/// 与 Minecraft 世界坐标一致：`+X` 正东、`+Y` 天顶、`+Z` 正南。
///
/// | uniform | 类型 | 含义 |
/// |---------|------|------|
/// | `rcpEnabled` | `float` | `1` 表示本模组正在接管天空；`0` 表示应回退到原版逻辑 |
/// | `rcpSunDir` | `vec3` | 世界空间单位向量，指向真实太阳 |
/// | `rcpMoonDir` | `vec3` | 世界空间单位向量，指向月亮（当前与太阳对跖） |
/// | `rcpCelestialPole` | `vec3` | 世界空间单位向量，指向北天极；高度角等于纬度 |
/// | `rcpSkyRotation` | `mat4` | 世界空间 → 星图本地空间；`mat3` 部分即 `R_true⁻¹` |
/// | `rcpSunAltitude` | `float` | 太阳高度角，弧度，地平线以上为正 |
/// | `rcpSunAzimuth` | `float` | 太阳方位角，弧度，`0` 正北、`π/2` 正东 |
///
/// `rcpSkyRotation` 的用法：
///
/// ```glsl
/// vec3 celestialDir = mat3(rcpSkyRotation) * normalize(worldDir);
/// vec2 starUv = cubic_uv(celestialDir);
/// ```
///
/// 因为它是「世界 → 本地」，所以本地空间中的星星不随时间漂移；太阳方向则是
/// `rcpSunDir`，两者由同一个 `R_true` 导出，不会出现「星星和太阳各转各的」。
public final class RcpShaderUniforms
{
	private static final float TAU = ( float )( Math.PI * 2.0D );
	
	private static final Vector3f ZERO = new Vector3f( );
	private static final Vector3f UP = new Vector3f( 0.0F, 1.0F, 0.0F );
	private static final Matrix4f IDENTITY = new Matrix4f( );
	
	private static final Vector3f SUN_DIRECTION = new Vector3f( );
	private static final Vector3f MOON_DIRECTION = new Vector3f( );
	private static final Vector3f CELESTIAL_POLE = new Vector3f( );
	private static final Matrix4f WORLD_TO_CELESTIAL = new Matrix4f( );
	
	private RcpShaderUniforms( ) { }
	
	/// `1` 表示当前世界由本模组接管；`0` 表示光影包应使用原版路径。
	public static float enabled( )
	{
		return realcelestialpositions$activeLevel( ) == null ? 0.0F : 1.0F;
	}
	
	/// 世界空间的太阳方向。未接管时返回零向量，调用方应先用 `rcpEnabled` 判断。
	@NotNull
	public static Vector3f sunDirection( )
	{
		ClientLevel level = realcelestialpositions$activeLevel( );
		if( level == null ) return ZERO;
		
		var direction = RealCelestialRotation.sunDirection(
			level,
			ClientSkyTimeMapper.observerZ( level ),
			realcelestialpositions$partialTick( )
		);
		
		SUN_DIRECTION.set( ( float )direction.x, ( float )direction.y, ( float )direction.z );
		return SUN_DIRECTION;
	}
	
	/// 世界空间的月亮方向。当前月亮与太阳严格对跖，与 `LevelRenderer` 的绘制一致。
	@NotNull
	public static Vector3f moonDirection( )
	{
		Vector3f sun = sunDirection( );
		if( sun == ZERO ) return ZERO;
		
		MOON_DIRECTION.set( -sun.x, -sun.y, -sun.z );
		return MOON_DIRECTION;
	}
	
	/// 世界空间的北天极方向；南半球时它位于地平线以下，这是正确的天文定义。
	@NotNull
	public static Vector3f celestialPole( )
	{
		ClientLevel level = realcelestialpositions$activeLevel( );
		if( level == null ) return UP;
		
		double latitude = RealCelestialRotation.latitude( level, ClientSkyTimeMapper.observerZ( level ) );
		if( !Double.isFinite( latitude ) ) latitude = 0.0D;
		
		// 北天极位于正北、高度角等于纬度处：(0, sin φ, -cos φ)
		float radians = ( float )Math.toRadians( Mth.clamp( latitude, -90.0D, 90.0D ) );
		CELESTIAL_POLE.set( 0.0F, Mth.sin( radians ), -Mth.cos( radians ) );
		return CELESTIAL_POLE;
	}
	
	/// 世界空间 → 星图本地空间的旋转。未接管时返回单位矩阵。
	@NotNull
	public static Matrix4f skyRotation( )
	{
		ClientLevel level = realcelestialpositions$activeLevel( );
		if( level == null ) return IDENTITY;
		
		Quaternionf rotation = RealCelestialRotation.compute(
			level,
			ClientSkyTimeMapper.observerZ( level ),
			realcelestialpositions$partialTick( )
		);
		
		// R_true 是「本地 → 世界」，取共轭得到「世界 → 本地」。
		WORLD_TO_CELESTIAL.rotation( rotation.conjugate( ) );
		return WORLD_TO_CELESTIAL;
	}
	
	/// 太阳高度角（弧度）。未接管时返回 `0`。
	public static float sunAltitude( )
	{
		Vector3f sun = sunDirection( );
		if( sun == ZERO ) return 0.0F;
		
		return ( float )Math.asin( Mth.clamp( sun.y, -1.0F, 1.0F ) );
	}
	
	/// 太阳方位角（弧度），`0` 正北、`π/2` 正东。未接管时返回 `0`。
	public static float sunAzimuth( )
	{
		Vector3f sun = sunDirection( );
		if( sun == ZERO ) return 0.0F;
		
		// 正北是 -Z，正东是 +X
		float azimuth = ( float )Math.atan2( sun.x, -sun.z );
		if( azimuth < 0.0F ) azimuth += TAU;
		
		return azimuth;
	}
	
	/// 只在「主世界式天空 + 本模组启用 + 没有回退给光影」时返回世界，否则返回 `null`。
	@Nullable
	private static ClientLevel realcelestialpositions$activeLevel( )
	{
		ClientLevel level = Minecraft.getInstance( ).level;
		if( level == null ) return null;
		
		return ClientSkyTimeMapper.isActive( level ) ? level : null;
	}
	
	private static float realcelestialpositions$partialTick( )
	{
		return CapturedRenderingState.INSTANCE.getTickDelta( );
	}
}
