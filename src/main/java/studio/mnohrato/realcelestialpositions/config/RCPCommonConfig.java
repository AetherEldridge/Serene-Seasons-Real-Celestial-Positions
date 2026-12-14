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

package studio.mnohrato.realcelestialpositions.config;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import org.jetbrains.annotations.NotNull;
import studio.mnohrato.realcelestialpositions.SSRealCelestialPositions;
import studio.mnohrato.realcelestialpositions.celestial.AstronomySettings;
import studio.mnohrato.realcelestialpositions.celestial.CelestialSettings;

/// ### 天文规律（双端通用）
///
/// 这些选项同时决定客户端的天空表现和服务端的游戏机制（例如生物生成），
/// 因此放在 `COMMON` 配置中，而不是只影响渲染的 `CLIENT` 配置。
///
/// 配置会在模组加载阶段读取；每次进入世界时 {@link CelestialSettings} 还会再取
/// 一份快照，避免在游戏过程中反复读取配置文件。
///
/// 在专用服务器上，服务端与客户端各自读取自己 `config` 目录中的 `common.toml`；
/// 若希望天空表现与服务端机制完全一致，请把同一份文件放到两端的对应位置。
@Mod.EventBusSubscriber(
	modid = SSRealCelestialPositions.MOD_ID,
	bus = Mod.EventBusSubscriber.Bus.MOD
)
public class RCPCommonConfig
{
	/// 纬度从哪里来
	public enum LatitudeMode
	{
		/// 使用配置中的 fixedLatitude
		FIXED,
		/// 由世界坐标 Z 计算：Z 为负（北）得到正纬度，Z 为正（南）得到负纬度
		WORLD_Z
	}
	
	private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder( );
	
	private static final ForgeConfigSpec SPEC;
	
	public static final ForgeConfigSpec.BooleanValue ENABLED;
	public static final ForgeConfigSpec.EnumValue< LatitudeMode > LATITUDE_MODE;
	public static final ForgeConfigSpec.DoubleValue FIXED_LATITUDE;
	public static final ForgeConfigSpec.DoubleValue BLOCKS_PER_DEGREE;
	public static final ForgeConfigSpec.DoubleValue AXIAL_TILT;
	public static final ForgeConfigSpec.DoubleValue SEASON_PHASE_OFFSET;
	
	static
	{
		BUILDER.comment(
			"天文规律配置。这些值同时影响客户端的天空渲染和服务端的亮度、生物生成。",
			"Astronomy options. These values affect both client-side sky rendering and server-side brightness and mob spawning."
		).push( "celestial" );
		
		ENABLED = BUILDER.comment(
			"是否用真实的天文规律计算太阳和月亮的位置与亮度。",
			"关闭后完全使用原版逻辑，本模组不会改动天空，也不会影响生物生成。",
			"Whether to use real astronomical positions and brightness for the sun and moon.",
			"When disabled the vanilla behavior is kept on both the client and the server."
		).define( "enabled", true );
		
		LATITUDE_MODE = BUILDER.comment(
			"纬度来源。",
			"FIXED: 时刻使用 fixedLatitude；",
			"WORLD_Z: 由玩家所在的世界坐标 Z 计算，配合 blocksPerDegree 可以让不同纬度（甚至极地）出现不同的昼夜。",
			"How the observer latitude is determined.",
			"FIXED: always use fixedLatitude.",
			"WORLD_Z: derive it from the world Z coordinate; see blocksPerDegree."
		).defineEnum( "latitudeMode", LatitudeMode.FIXED );
		
		FIXED_LATITUDE = BUILDER.comment(
			"FIXED 模式下的纬度（度）。正值为北半球，负值为南半球。",
			"|lat| 超过 66.5 时会出现极昼、极夜。",
			"Latitude in degrees for FIXED mode. Positive is north, negative is south.",
			"Polar day / night appear once |lat| exceeds 66.5."
		).defineInRange( "fixedLatitude", 45.0D, -90.0D, 90.0D );
		
		BLOCKS_PER_DEGREE = BUILDER.comment(
			"WORLD_Z 模式下多少格对应 1 度纬度。",
			"数值越小，走同样的距离纬度变化越快。",
			"How many blocks correspond to one degree of latitude in WORLD_Z mode."
		).defineInRange( "blocksPerDegree", 1000.0D, 1.0D, 1000000.0D );
		
		AXIAL_TILT = BUILDER.comment(
			"地轴倾角（度），真实地球约为 23.4393。",
			"取负值相当于把南北半球的季节对调。",
			"0 表示没有四季，太阳永远直射赤道。",
			"The axial tilt in degrees; the real Earth is about 23.4393.",
			"A negative value swaps the seasons of the two hemispheres.",
			"Set to 0 to remove the seasons entirely."
		).defineInRange( "axialTilt", 23.4393D, -180.0D, 180.0D );
		
		SEASON_PHASE_OFFSET = BUILDER.comment(
			"一年进度的相位偏移（0 ~ 1 之间的小数），用于把 Serene Seasons 的季节周期",
			"对齐到真实的太阳直射点。Angles.getSun 中 0 为冬至、0.25 为春分、",
			"0.5 为夏至、0.75 为秋分。默认 0.25 表示季节周期起点是春分。",
			"Phase offset added to the year progress reported by Serene Seasons.",
			"In Angles.getSun 0 is the winter solstice, 0.25 the spring equinox,",
			"0.5 the summer solstice and 0.75 the autumn equinox."
		).defineInRange( "seasonPhaseOffset", 0.25D, -1.0D, 1.0D );
		
		BUILDER.pop( );
		
		SPEC = BUILDER.build( );
	}
	
	private RCPCommonConfig( ) { }
	
	@NotNull
	public static ForgeConfigSpec spec( )
	{
		return SPEC;
	}
	
	/// @return 通用配置是否已经由 Forge 加载完成
	public static boolean isLoaded( )
	{
		return SPEC.isLoaded( );
	}
	
	/// #### 读取当前配置的一份不可变快照
	///
	/// 配置尚未加载时返回 {@link AstronomySettings#DEFAULTS}，使加载界面等早期阶段
	/// 也能安全地计算天体位置。
	///
	/// @return 当前天文设置
	@NotNull
	public static AstronomySettings snapshot( )
	{
		if( !SPEC.isLoaded( ) ) return AstronomySettings.DEFAULTS;
		
		try
		{
			return new AstronomySettings(
				ENABLED.get( ),
				LATITUDE_MODE.get( ),
				FIXED_LATITUDE.get( ),
				BLOCKS_PER_DEGREE.get( ),
				AXIAL_TILT.get( ),
				SEASON_PHASE_OFFSET.get( )
			);
		}
		catch( IllegalStateException e )
		{
			return AstronomySettings.DEFAULTS;
		}
	}
	
	/// 配置加载或重载后丢弃每个世界的旧快照，下一次访问会重新读取。
	@SubscribeEvent
	static void onLoad( @NotNull ModConfigEvent event )
	{
		if( event.getConfig( ).getSpec( ) != SPEC ) return;
		
		CelestialSettings.clear( );
	}
}
