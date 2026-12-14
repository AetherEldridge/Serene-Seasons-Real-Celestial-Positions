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

package studio.mnohrato.realcelestialpositions.celestial;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.DimensionType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import studio.mnohrato.realcelestialpositions.season.Angles;
import studio.mnohrato.realcelestialpositions.season.SeasonAPIHelper;

/// ### 真实太阳高度角 → 原版天空时间角（双端通用）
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
///
/// 这个类只依赖 `Level`，因此客户端的天空渲染和服务端的逻辑亮度可以共用同一套
/// 计算；客户端额外的相机位置与光影判断放在
/// {@link studio.mnohrato.realcelestialpositions.client.ClientSkyTimeMapper}。
public final class SkyTimeMapper
{
	private static final long TICKS_PER_DAY = 24000L;
	private static final double TAU = Math.PI * 2.0D;
	
	private SkyTimeMapper( ) { }
	
	/// #### 计算当前应当使用的原版天空时间角
	///
	/// 观测者纬度由 {@link #observerZ(Level)} 决定：优先使用世界中的第一个玩家，
	/// 没有玩家时退回世界出生点。
	///
	/// @param level 当前世界
	/// @return 用于天空渲染和逻辑亮度的时间角
	public static float mapTimeOfDay( @NotNull Level level )
	{
		return mapTimeOfDay( level, observerZ( level ) );
	}
	
	/// #### 计算指定 Z 坐标处应当使用的原版天空时间角
	///
	/// 返回值与 `getTimeOfDay` 完全同义：`0` 为正午、`0.25` 为日落、`0.5` 为午夜、
	/// `0.75` 为日出。当本模组不接管天空时（非主世界式天空、配置关闭、固定时间
	/// 维度），返回未修改的原版值。
	///
	/// @param level     当前世界
	/// @param observerZ 观测者所在的世界坐标 Z
	/// @return 用于天空渲染和逻辑亮度的时间角
	public static float mapTimeOfDay( @NotNull Level level, double observerZ )
	{
		float vanilla = vanillaTimeOfDay( level );
		
		if( !isActive( level ) ) return vanilla;
		
		Angles.SphCoor sun = computeSun( level, observerZ );
		if( sun == null ) return vanilla;
		
		double day = dayProgress( level );
		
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
	/// `-90` 为正南。本模组没有接管天空时返回 `NaN`，调用方应当保持原版行为。
	///
	/// @param level     当前世界，可以为 `null`
	/// @param observerZ 观测者所在的世界坐标 Z
	/// @return 方位角（度），或 `NaN`
	public static float sunAzimuth( @Nullable Level level, double observerZ )
	{
		if( level == null || !isActive( level ) ) return Float.NaN;
		
		Angles.SphCoor sun = computeSun( level, observerZ );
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
	
	/// #### 本模组是否应当接管这个世界的太阳
	///
	/// 这里刻意不使用 `ClientLevel#effects()`：那是客户端类，专用服务端无法加载。
	/// `effectsLocation` 与客户端选择的 `DimensionSpecialEffects` 一一对应，
	/// 主世界式的 `NORMAL` 天空对应的就是 `minecraft:overworld`。
	///
	/// @param level 当前世界
	/// @return 是否应当使用真实天文位置
	@SuppressWarnings(
		value = "BooleanMethodIsAlwaysInverted"
	)
	public static boolean isActive( @NotNull Level level )
	{
		DimensionType dimensionType = level.dimensionType( );
		
		// 固定时间的维度应当保持原版设定
		if( dimensionType.hasFixedTime( ) ) return false;
		
		// 只有常规天空（主世界式）才存在太阳
		if( !BuiltinDimensionTypes.OVERWORLD_EFFECTS.equals( dimensionType.effectsLocation( ) ) ) return false;
		
		return CelestialSettings.of( level ).enabled( );
	}
	
	/// #### 真实太阳高度角对应的逻辑天空亮度
	///
	/// 返回值与 `Level#updateSkyBrightness` 写入的 `skyDarken` 同义：`0` 为最亮，
	/// `11` 为最暗。公式与原版逐项对应，只是把 `cos(2π · t)` 换成真实太阳高度，
	/// 因此极昼时即使游戏刻是午夜也会是 `0`，极夜时即使正午也会接近 `11`。
	///
	/// 这个值只用于 {@link Level#getSkyDarken()} 的逻辑亮度（生物生成、光照查询）；
	/// `Level#updateSkyBrightness` 写入的字段仍然保持原版，`isDay` / `isNight` 和
	/// 睡觉判定因此不受影响。
	///
	/// @param level 当前世界
	/// @return `0` ~ `11` 的亮度值；本模组未接管时返回 `-1`
	public static int logicalSkyDarken( @NotNull Level level )
	{
		if( !isActive( level ) ) return -1;
		
		Angles.SphCoor sun = computeSun( level, observerZ( level ) );
		if( sun == null ) return -1;
		
		// 原版：d2 = 0.5 + 2 · clamp(cos(2π · t), -0.25, 0.25)
		// 这里 cos(2π · t) 就是真实太阳方向的 y 分量
		double sunHeight = Math.sin( Math.toRadians( sun.elevation( ) ) );
		double brightness = 0.5D + 2.0D * Mth.clamp( sunHeight, -0.25D, 0.25D );
		
		double rain = 1.0D - level.getRainLevel( 1.0F ) * 5.0D / 16.0D;
		double thunder = 1.0D - level.getThunderLevel( 1.0F ) * 5.0D / 16.0D;
		
		return ( int )( ( 1.0D - brightness * rain * thunder ) * 11.0D );
	}
	
	/// #### 一天的进度
	///
	/// `0` 为早上 6:00、`0.25` 为正午、`0.5` 为 18:00、`0.75` 为午夜，与 `Angles.getSun` 一致。
	///
	/// @param level 当前世界
	/// @return `[0, 1)` 的一天进度
	public static double dayProgress( @NotNull Level level )
	{
		return Math.floorMod( level.getDayTime( ), TICKS_PER_DAY ) / ( double )TICKS_PER_DAY;
	}
	
	/// #### 观测者所在的世界坐标 Z
	///
	/// 服务端没有相机，优先使用世界中的第一个玩家；加载界面或还没有玩家时退回
	/// 世界出生点。客户端渲染需要更精确的相机位置，会改用
	/// {@link studio.mnohrato.realcelestialpositions.client.ClientSkyTimeMapper#observerZ}。
	///
	/// @param level 当前世界
	/// @return 观测者 Z 坐标
	public static double observerZ( @NotNull Level level )
	{
		for( Player player : level.players( ) )
		{
			if( player != null && player.isAlive( ) ) return player.getZ( );
		}
		
		return level.getSharedSpawnPos( ).getZ( );
	}
	
	/// #### 计算真实太阳位置
	///
	/// @param level     当前世界
	/// @param observerZ 观测者所在的世界坐标 Z
	/// @return 太阳的球坐标；本模组未接管天空时返回 `null`
	@Nullable
	public static Angles.SphCoor computeSun( @NotNull Level level, double observerZ )
	{
		if( !isActive( level ) ) return null;
		
		AstronomySettings settings = CelestialSettings.of( level );
		
		double year = SeasonAPIHelper.getTimeInYear( level ) + settings.seasonPhaseOffset( );
		double latitude = settings.latitude( observerZ );
		double axialTilt = settings.axialTilt( );
		if( !Double.isFinite( year ) ) year = 0.0D;
		if( !Double.isFinite( latitude ) ) latitude = 0.0D;
		if( !Double.isFinite( axialTilt ) ) axialTilt = 0.0D;
		
		return Angles.getSun( year, dayProgress( level ), latitude, axialTilt );
	}
}
