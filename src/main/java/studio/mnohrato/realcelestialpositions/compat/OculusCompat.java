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

package studio.mnohrato.realcelestialpositions.compat;

import net.minecraftforge.fml.ModList;
import org.jetbrains.annotations.Nullable;
import studio.mnohrato.realcelestialpositions.SSRealCelestialPositions;

import java.lang.reflect.Method;

/// ### Oculus / Iris 光影兼容
///
/// 光影包会接管天空的着色器阶段（`WorldRenderingPhase`），并且用自己的一套
/// `sunAngle` / `sunPosition` 计算太阳位置、阴影和光照。本模组只替换了
/// `LevelRenderer#renderSky` 中太阳、月亮所在的那一次姿态旋转，如果继续在光影下生效，
/// 可见的太阳就会与阴影和光照方向不一致。
///
/// 因此默认在检测到光影包启用时放弃修改（`RCPClientConfig#shaderPackFallback`），
/// 把天空完全交还给原版（以及光影）。关掉这个开关之后，本模组会同时改写
/// Oculus 那边的天体 uniform 和阴影相机，让「画出来的太阳」和「参与光照的太阳」
/// 保持一致，详见
/// {@link studio.mnohrato.realcelestialpositions.mixin.client.oculus.CelestialUniformsMixin}。
///
/// 这里用反射而不是直接引用，是因为 Oculus 对本模组来说是可选依赖。
public final class OculusCompat
{
	private static final String IRIS_CLASS = "net.irisshaders.iris.Iris";
	private static final String PACK_IN_USE_METHOD = "isPackInUseQuick";
	
	@Nullable
	private static Method packInUseMethod;
	
	private static boolean resolved;
	
	/// 光影包声明的 `sunPathRotation`，由
	/// {@link studio.mnohrato.realcelestialpositions.mixin.client.oculus.CelestialUniformsMixin}
	/// 在 `CelestialUniforms` 构造时写入。
	///
	/// Oculus 会把它作为一次 `ZP(sunPathRotation)` 插进原版天空的姿态里，用来把
	/// 「正东 - 天顶 - 正西」那个固定大圆倾斜成某个纬度的样子。本模组自己有真实的
	/// 赤纬和纬度，这个额外的倾斜只会让太阳偏离真实位置，所以它必须被抵消掉；
	/// 但要抵消就得先知道它的值，而它只存在于 Oculus 的 `PackDirectives` 里。
	private static volatile float sunPathRotation;
	
	private OculusCompat( ) { }
	
	/// @return 当前是否正在用光影包渲染世界
	public static boolean isShaderPackActive( )
	{
		if( !ModList.get( ).isLoaded( "oculus" ) ) return false;
		
		if( !resolved )
		{
			resolved = true;
			
			try
			{
				packInUseMethod = Class.forName( IRIS_CLASS ).getMethod( PACK_IN_USE_METHOD );
			}
			catch( Throwable throwable )
			{
				SSRealCelestialPositions.LOGGER.warn( "Oculus is loaded but its shader pack state cannot be queried; assuming no shader pack is active.", throwable );
			}
		}
		
		if( packInUseMethod == null ) return false;
		
		try
		{
			return Boolean.TRUE.equals( packInUseMethod.invoke( null ) );
		}
		catch( Throwable throwable )
		{
			return false;
		}
	}
	
	/// #### 记录光影包声明的太阳路径倾角
	///
	/// 由 `CelestialUniforms` 的构造函数调用；每次重新加载光影包都会创建新的实例，
	/// 因此这里总是最新的值。
	///
	/// @param value 光影包 `shaders.properties` 里的 `sunPathRotation`
	public static void captureSunPathRotation( float value )
	{
		sunPathRotation = value;
	}
	
	/// #### 当前需要从原版天空姿态里抵消掉的太阳路径倾角
	///
	/// 没有光影包正在渲染时返回 `0`：此时 Oculus 根本不会插入那次 `ZP` 旋转，
	/// 贸然抵消反而会把太阳转偏。
	///
	/// @return 需要抵消的角度（度）
	public static float sunPathRotation( )
	{
		if( !isShaderPackActive( ) ) return 0.0F;
		
		return sunPathRotation;
	}
}
