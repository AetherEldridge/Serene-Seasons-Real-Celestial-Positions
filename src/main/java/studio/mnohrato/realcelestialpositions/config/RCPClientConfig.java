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

package studio.mnohrato.realcelestialpositions.config;

import net.minecraft.util.Mth;
import net.minecraftforge.common.ForgeConfigSpec;
import org.jetbrains.annotations.NotNull;

public class RCPClientConfig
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
	public static final ForgeConfigSpec.BooleanValue SHADER_PACK_FALLBACK;
	
	static
	{
		BUILDER.comment(
			"基本渲染配置。",
			"Basic rendering options."
		).push( "celestial" );
		
		ENABLED = BUILDER.comment(
			"是否用真实的天文规律渲染太阳和月亮。",
			"关闭后完全使用原版渲染，本模组不会改动天空。",
			"Whether to render the sun and moon at their real astronomical positions.",
			"When disabled the vanilla sky is left completely untouched."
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
		
		BUILDER.comment(
			"光影包相关设置。",
			"Shaderpack options."
		).push( "shaders" );
		
		SHADER_PACK_FALLBACK = BUILDER.comment(
			"检测到 Oculus / Iris 正在使用光影包时，交还原版渲染。",
			"光影包有自己的一套太阳位置与光照计算，强行修改姿态会让阴影、",
			"光照与可见太阳不一致；因此默认在这种情况下不生效。",
			"Fall back to vanilla rendering while an Oculus / Iris shader pack is active.",
			"Shader packs compute the sun position and lighting on their own, so overriding",
			"only the sky pose would make shadows and lighting disagree with the visible sun."
		).define( "shaderPackFallback", true );
		
		BUILDER.pop( );
		
		SPEC = BUILDER.build( );
	}
	
	private RCPClientConfig( ) { }
	
	@NotNull
	public static ForgeConfigSpec spec( )
	{
		return SPEC;
	}
	
	/// #### 观测者纬度（度）
	///
	/// @param z 相机所在的世界坐标 Z
	/// @return -90 ~ 90 之间的纬度，正值为北半球
	public static double latitude( double z )
	{
		return switch( value( LATITUDE_MODE, LatitudeMode.FIXED ) )
		{
			case FIXED -> Mth.clamp( value( FIXED_LATITUDE, 45.0D ), -90.0D, 90.0D );
			case WORLD_Z -> Mth.clamp( -z / value( BLOCKS_PER_DEGREE, 1000.0D ), -90.0D, 90.0D );
		};
	}
	
	public static double latitude( )
	{
		return Mth.clamp( value( FIXED_LATITUDE, 45.0D ), -90.0D, 90.0D );
	}
	
	@SuppressWarnings(
		value = "BooleanMethodIsAlwaysInverted"
	)
	public static boolean enabled( )
	{
		return value( ENABLED, Boolean.TRUE );
	}
	
	public static double axialTilt( )
	{
		return value( AXIAL_TILT, 23.4393D );
	}
	
	public static double seasonPhaseOffset( )
	{
		return value( SEASON_PHASE_OFFSET, 0.25D );
	}
	
	public static boolean shaderPackFallback( )
	{
		return value( SHADER_PACK_FALLBACK, Boolean.TRUE );
	}
	
	private static < T > T value( @NotNull ForgeConfigSpec.ConfigValue< T > specValue, @NotNull T fallback )
	{
		// 配置尚未加载（例如在加载界面渲染天空）时使用默认值
		if( !SPEC.isLoaded( ) ) return fallback;
		
		try
		{
			return specValue.get( );
		}
		catch( IllegalStateException e )
		{
			return fallback;
		}
	}
}
