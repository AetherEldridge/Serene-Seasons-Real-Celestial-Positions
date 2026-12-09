/*
 * Copyright (C) 2026 Aether Eldridge <https://github.com/AetherEldridge>
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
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
/// `sunAngle` 计算太阳位置、阴影和光照。本模组只替换了 `LevelRenderer#renderSky`
/// 中太阳、月亮所在的那一次姿态旋转，如果继续在光影下生效，可见的太阳就会与
/// 阴影和光照方向不一致，反而更糟。
///
/// 因此默认在检测到光影包启用时放弃修改，把天空完全交还给原版（以及光影）。
/// 这里用反射而不是直接引用，是因为 Oculus 对本模组来说是可选依赖。
public final class OculusCompat
{
	private static final String IRIS_CLASS = "net.irisshaders.iris.Iris";
	private static final String PACK_IN_USE_METHOD = "isPackInUseQuick";
	
	@Nullable
	private static Method packInUseMethod;
	
	private static boolean resolved;
	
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
}
