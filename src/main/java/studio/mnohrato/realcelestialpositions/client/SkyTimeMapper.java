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

package studio.mnohrato.realcelestialpositions.client;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import studio.mnohrato.realcelestialpositions.compat.OculusCompat;
import studio.mnohrato.realcelestialpositions.config.RCPClientConfig;
import studio.mnohrato.realcelestialpositions.mixin.client.LevelRendererMixin;
import studio.mnohrato.realcelestialpositions.season.Angles;
import studio.mnohrato.realcelestialpositions.season.SeasonAPIHelper;

/// ### 真实太阳高度角 → 原版天空时间角
///
/// 原版所有与太阳相关的天空颜色和亮度，最终都只由 `LevelTimeAccess#getTimeOfDay`
/// 返回的“时间角” `t` 驱动：
///
/// - `ClientLevel#getSkyColor` / `getSkyDarken` / `getStarBrightness` / `getCloudColor`
/// - `FogRenderer#setupColor` 里依赖天空亮度的雾色，以及日出/日落颜色
/// - `DimensionSpecialEffects#getSunriseColor` 的地平线光晕
///
/// 这些公式都把 `cos(2π · t)` 当作太阳的“高度”（也就是天球方向向量的 `y` 分量），
/// 而 `t` 与游戏刻之间的换算又被
/// `DimensionType#timeOfDay(long)` 做过一次非线性压缩。真实太阳的方向由
/// {@link Angles#getSun} 给出，高度角为 `elevation` 时 `y = sin(elevation)`。
///
/// 因此只要解出 `cos(2π · t) = sin(elevation)`，就得到了“原版中太阳高度角相同的
/// 时刻”：下午一侧是 `t = acos(sin(elevation)) / 2π`，上午一侧是
/// `t = 1 - acos(sin(elevation)) / 2π`。同一个高度角一天会出现两次，用时角的
/// 符号区分是上午还是下午即可。
///
/// `partialTick` 在这里被有意忽略：1.20.1 的原版 `getTimeOfDay` 本身就无视它
/// （只读取 `dayTime`），天空按游戏刻更新，本模组保持同样的节奏。
public final class SkyTimeMapper
{
	private static final long TICKS_PER_DAY = 24000L;
	private static final double TAU = Math.PI * 2.0D;
	
	private SkyTimeMapper( ) { }
	
	/// #### 计算当前应当使用的原版天空时间角
	///
	/// 返回值与 `getTimeOfDay` 完全同义：`0` 为正午、`0.25` 为日落、`0.5` 为午夜、
	/// `0.75` 为日出。当本模组不接管天空时（非 `ClientLevel`、非主世界式天空、
	/// 配置关闭、光影接管、固定时间维度），返回未修改的原版值。
	///
	/// @param level 当前世界
	/// @return 用于天空渲染的时间角
	public static float mapTimeOfDay( @NotNull Level level )
	{
		float vanilla = vanillaTimeOfDay( level );
		
		if( !( level instanceof ClientLevel clientLevel ) ) return vanilla;
		
		Angles.SphCoor sun = computeSun( clientLevel );
		if( sun == null ) return vanilla;
		
		double day = dayProgress( clientLevel );
		
		// 时角为负表示太阳还在上午一侧（正在升起），为正表示已经过了正午
		double hourAngle = TAU * day - Math.PI * 0.5D;
		boolean morning = Math.sin( hourAngle ) < 0.0D;
		
		double mapped = celestialAngleForElevation( sun.elevation( ), morning );
		
		// 太阳在天顶时上午分支会算出 1.0，折算回 [0, 1)
		return ( float )( mapped - Math.floor( mapped ) );
	}
	
	/// #### 当前太阳的方位角
	///
	/// 与 `Angles.getSun` 的约定一致：`0` 为正西、`90` 为正北、`180` 为正东、
	/// `-90` 为正南。本模组没有接管天空（非 `ClientLevel`、配置关闭、光影接管、
	/// 固定时间维度、非主世界式天空）时返回 `NaN`，调用方应当保持原版行为。
	///
	/// 原版把日出/日落光晕固定在正东或正西，就是因为缺少这个方位角。
	///
	/// @param level 当前世界，可以为 `null`
	/// @return 方位角（度），或 `NaN`
	public static float sunAzimuth( @Nullable Level level )
	{
		if( !( level instanceof ClientLevel clientLevel ) ) return Float.NaN;
		
		Angles.SphCoor sun = computeSun( clientLevel );
		return sun == null ? Float.NaN : ( float )sun.azimuth( );
	}
	
	/// #### 把太阳高度角换算成原版天空时间角
	///
	/// @param elevation 太阳高度角（度），正值为地平线以上
	/// @param morning   `true` 表示上午一侧（太阳正在升起），`false` 表示下午一侧
	/// @return 与 `getTimeOfDay` 同义的时间角
	public static double celestialAngleForElevation( double elevation, boolean morning )
	{
		// 原版天空公式里的“太阳高度”是 cos(2π · t)，即天球方向的 y 分量
		double sunHeight = Math.sin( Math.toRadians( elevation ) );
		sunHeight = Math.max( -1.0D, Math.min( 1.0D, sunHeight ) );
		
		// 从正午（0）到午夜（0.5）这一段对应的角度
		double fromNoon = Math.acos( sunHeight ) / TAU;
		
		// 下午：0（正午）~ 0.5（午夜）；上午：0.5（午夜）~ 1（次日正午）
		return morning ? 1.0D - fromNoon : fromNoon;
	}
	
	/// #### 原版 `getTimeOfDay` 的等价实现
	///
	/// 这里不直接调用 `Level#getTimeOfDay`：那是 `LevelTimeAccess` 的接口默认方法，
	/// 在正式环境会被重映射成 SRG 名，从子类类型发起的调用能否被正确重映射并不直观；
	/// 而 `getDayTime`、`dimensionType`、`timeOfDay` 都是在类里声明的方法，重映射没有歧义。
	///
	/// @param level 当前世界
	/// @return 未修改的原版时间角
	public static float vanillaTimeOfDay( @NotNull Level level )
	{
		return level.dimensionType( ).timeOfDay( level.getDayTime( ) );
	}
	
	/// #### 计算真实太阳位置
	///
	/// @param level 当前客户端世界
	/// @return 本模组未接管天空时返回 `null`
	@Nullable
	private static Angles.SphCoor computeSun( @NotNull ClientLevel level )
	{
		if( !isActive( level ) ) return null;
		
		double day = dayProgress( level );
		double year = SeasonAPIHelper.getTimeInYear( level ) + RCPClientConfig.seasonPhaseOffset( );
		double latitude = RCPClientConfig.latitude( observerZ( level ) );
		double axialTilt = RCPClientConfig.axialTilt( );
		if( !Double.isFinite( year ) ) year = 0.0D;
		if( !Double.isFinite( latitude ) ) latitude = 0.0D;
		if( !Double.isFinite( axialTilt ) ) axialTilt = 0.0D;
		
		return Angles.getSun( year, day, latitude, axialTilt );
	}
	
	/// #### 一天的进度
	///
	/// `0` 为早上 6:00、`0.25` 为正午、`0.5` 为 18:00、`0.75` 为午夜，与 `Angles.getSun` 一致。
	private static double dayProgress( @NotNull ClientLevel level )
	{
		return Math.floorMod( level.getDayTime( ), TICKS_PER_DAY ) / ( double )TICKS_PER_DAY;
	}
	
	private static boolean isActive( @NotNull ClientLevel level )
	{
		// 只有常规天空（主世界式）才存在太阳
		if( level.effects( ).skyType( ) != DimensionSpecialEffects.SkyType.NORMAL ) return false;
		
		// 固定时间的维度应当保持原版设定
		if( level.dimensionType( ).hasFixedTime( ) ) return false;
		
		if( !RCPClientConfig.enabled( ) ) return false;
		return !RCPClientConfig.shaderPackFallback( ) || !OculusCompat.isShaderPackActive( );
	}
	
	/// #### 观测者所在的世界坐标 Z
	///
	/// 与 {@link LevelRendererMixin} 保持一致，
	/// 优先使用相机的 Z（太阳是相对相机绘制的），其次退回到玩家和世界出生点。
	/// `ClientLevel` 构造时也会调用一次 `updateSkyBrightness`，此时相机和玩家都还不存在。
	@SuppressWarnings(
		value = "ConstantValue"
	)
	private static double observerZ( @NotNull ClientLevel level )
	{
		Minecraft minecraft = Minecraft.getInstance( );
		if( minecraft != null && minecraft.gameRenderer != null )
		{
			Camera camera = minecraft.gameRenderer.getMainCamera( );
			if( camera != null && camera.isInitialized( ) ) return camera.getPosition( ).z;
			if( minecraft.player != null ) return minecraft.player.getZ( );
		}
		
		return level.getSharedSpawnPos( ).getZ( );
	}
}
