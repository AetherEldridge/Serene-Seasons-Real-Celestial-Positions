package studio.mnohrato.realcelestialpositions.season;

import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

public class Angles
{
	/// #### 计算太阳位置
	///
	/// @param year  从春分开始的一年进度，0.0 \~ 1.0
	/// @param day   从早上6点开始的一天进度，0.0 \~ 1.0
	/// @param lat   纬度，-90 \~ 90
	/// @param axial 地轴倾角，-180 \~ 180
	/// @return 高度角(度), 相对于正东的方位角(度)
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
		
		return new SphCoor( Math.toDegrees( elevation ), Math.toDegrees( azimuthFromEast ) );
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
