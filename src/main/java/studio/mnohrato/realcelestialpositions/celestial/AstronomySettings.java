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
import org.jetbrains.annotations.NotNull;
import studio.mnohrato.realcelestialpositions.config.RCPCommonConfig;

/// ### 一份天文设置快照
///
/// 与 Forge 的 `ConfigValue` 不同，这个 record 在创建后不会变化，可以安全地缓存到
/// 每个世界（{@link CelestialSettings}），也不会因为配置在另一个线程被重载而读到
/// 半新半旧的值。
///
/// @param enabled           是否启用真实天文规律
/// @param latitudeMode      纬度来源
/// @param fixedLatitude     {@link RCPCommonConfig.LatitudeMode#FIXED} 模式下的纬度
/// @param blocksPerDegree   {@link RCPCommonConfig.LatitudeMode#WORLD_Z} 模式下每度纬度对应的格数
/// @param axialTilt         地轴倾角（度）
/// @param seasonPhaseOffset 一年进度的相位偏移
public record AstronomySettings(
	boolean enabled,
	@NotNull RCPCommonConfig.LatitudeMode latitudeMode,
	double fixedLatitude,
	double blocksPerDegree,
	double axialTilt,
	double seasonPhaseOffset
)
{
	/// 配置尚未加载时使用的默认值，与配置文件的默认值保持一致。
	public static final AstronomySettings DEFAULTS = new AstronomySettings(
		true,
		RCPCommonConfig.LatitudeMode.FIXED,
		45.0D,
		1000.0D,
		23.4393D,
		0.25D
	);
	
	/// #### 观测者纬度（度）
	///
	/// 正值为北半球，负值为南半球。角度会限制在 -90 ~ 90 之间，
	/// 因此即使配置被手工改成极端值也不会产生无意义的天体位置。
	///
	/// @param z 观测者所在的世界坐标 Z
	/// @return -90 ~ 90 之间的纬度
	public double latitude( double z )
	{
		return switch( latitudeMode )
		{
			case FIXED -> Mth.clamp( fixedLatitude, -90.0D, 90.0D );
			case WORLD_Z -> Mth.clamp( -z / blocksPerDegree, -90.0D, 90.0D );
		};
	}
}
