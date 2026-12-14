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

package studio.mnohrato.realcelestialpositions.client;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import studio.mnohrato.realcelestialpositions.celestial.SkyTimeMapper;
import studio.mnohrato.realcelestialpositions.compat.OculusCompat;
import studio.mnohrato.realcelestialpositions.config.RCPClientConfig;

/// ### 客户端天空状态
///
/// 在通用计算 {@link SkyTimeMapper} 的基础上补充两件只有客户端才知道的事：
///
/// - 观测者的 Z 坐标优先取相机位置（太阳相对相机绘制，走动时更平滑）；
/// - 光影包启用时是否交还原版渲染。
///
/// 服务端的逻辑亮度不受光影选项影响，见 {@link SkyTimeMapper#logicalSkyDarken}。
public final class ClientSkyTimeMapper
{
	private ClientSkyTimeMapper( ) { }
	
	@SuppressWarnings(
		value = "BooleanMethodIsAlwaysInverted"
	)
	public static boolean isActive( @NotNull ClientLevel level )
	{
		if( !SkyTimeMapper.isActive( level ) ) return false;
		
		return !RCPClientConfig.shaderPackFallback( ) || !OculusCompat.isShaderPackActive( );
	}
	
	/// 客户端渲染使用的时间角；未接管时返回未修改的原版值
	public static float mapTimeOfDay( @NotNull ClientLevel level )
	{
		if( !isActive( level ) ) return SkyTimeMapper.vanillaTimeOfDay( level );
		
		return SkyTimeMapper.mapTimeOfDay( level, observerZ( level ) );
	}
	
	/// 客户端渲染使用的太阳方位角；未接管时返回 `NaN`
	public static float sunAzimuth( @Nullable Level level )
	{
		if( !( level instanceof ClientLevel clientLevel ) || !isActive( clientLevel ) ) return Float.NaN;
		
		return SkyTimeMapper.sunAzimuth( clientLevel, observerZ( clientLevel ) );
	}
	
	/// #### 观测者所在的世界坐标 Z
	///
	/// 优先使用相机的 Z（太阳是相对相机绘制的），其次退回到玩家和世界出生点。
	/// `ClientLevel` 构造时也会调用一次 `updateSkyBrightness`，此时相机和玩家都还不存在。
	public static double observerZ( @NotNull ClientLevel level )
	{
		Minecraft minecraft = Minecraft.getInstance( );
		Camera camera = minecraft.gameRenderer.getMainCamera( );
		if( camera.isInitialized( ) ) return camera.getPosition( ).z;
		if( minecraft.player != null ) return minecraft.player.getZ( );
		
		return level.getSharedSpawnPos( ).getZ( );
	}
}
