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

package studio.mnohrato.realcelestialpositions.season;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public class Angles
{
	/// #### 计算太阳位置
	///
	/// @param year  一年的进度，0.0 为冬至、0.25 为春分、0.5 为夏至、0.75 为秋分
	/// @param day   从早上6点开始的一天进度，0.0 \~ 1.0
	/// @param lat   纬度，-90 \~ 90（正值表示北半球）
	/// @param axial 地轴倾角，-180 \~ 180（正值时 `year = 0.5` 为北半球夏至）
	/// @return 高度角(度), 方位角(度)，方位角与世界方向的对应关系见 {@link #toDirection}
	@NotNull
	public static SphCoor getSun( double year, double day, double lat, double axial )
	{
		year = wrap01( year );
		day = wrap01( day );
		
		double latitude = Math.toRadians( Mth.clamp( lat, -90.0, 90.0 ) );
		double axialTilt = Math.toRadians( Mth.clamp( axial, -180.0, 180.0 ) );
		
		double declination = -axialTilt * Math.cos( 2.0 * Math.PI * year );
		
		double hourAngle = 2.0 * Math.PI * day - Math.PI * 0.5;
		
		double sinAlt = Math.sin( latitude ) * Math.sin( declination ) + Math.cos( latitude ) * Math.cos( declination ) * Math.cos( hourAngle );
		
		sinAlt = Mth.clamp( sinAlt, -1.0, 1.0 );
		double elevation = Math.asin( sinAlt );
		
		double azimuthFromNorth = Math.atan2( Math.sin( hourAngle ), Math.cos( hourAngle ) * Math.sin( latitude ) - Math.tan( declination ) * Math.cos( latitude ) );
		
		double azimuthFromEast = azimuthFromNorth - Math.PI * 0.5;
		azimuthFromEast = wrapPi( azimuthFromEast );
		
		return new SphCoor( Math.toDegrees( azimuthFromEast ), Math.toDegrees( elevation ) );
	}
	
	/// #### 把球坐标转换为 Minecraft 世界中的单位方向向量
	///
	/// Minecraft 的坐标轴：+X 为正东，+Z 为正南，+Y 为正上。
	///
	/// 按 {@link #getSun} 内部的方位角公式，其返回值与方向的对应关系为：
	///
	/// | 方位角 | 方向 |
	/// |-------|------|
	/// | 0     | 正西 |
	/// | 90    | 正北 |
	/// | 180   | 正东 |
	/// | -90   | 正南 |
	///
	/// 例如北半球（`lat > 0`）正午时方位角为 -90（正南），太阳位于正南；
	/// 春分时早上 6 点方位角为 180（正东），太阳刚好从正东升起。
	///
	/// @param coor 由 {@link #getSun} 计算出的球坐标
	/// @return 指向天体的单位向量
	@NotNull
	public static Vec3 toDirection( @NotNull SphCoor coor )
	{
		double azimuth = Math.toRadians( coor.azimuth( ) );
		double elevation = Math.toRadians( coor.elevation( ) );
		double horizontal = Math.cos( elevation );
		
		return new Vec3( -Math.cos( azimuth ) * horizontal, Math.sin( elevation ), -Math.sin( azimuth ) * horizontal );
	}
	
	private static double wrap01( double value )
	{
		value = value % 1.0;
		if( value < 0.0 ) value += 1.0;
		return value;
	}
	
	private static double wrapPi( double angle )
	{
		angle = angle % ( 2.0 * Math.PI );
		if( angle > Math.PI ) angle -= 2.0 * Math.PI;
		if( angle < -Math.PI ) angle += 2.0 * Math.PI;
		return angle;
	}
	
	public record SphCoor( double radius, double azimuth, double elevation )
	{
		public SphCoor( double azimuth, double elevation )
		{
			this( 0, azimuth, elevation );
		}
	}
}
