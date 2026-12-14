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

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import studio.mnohrato.realcelestialpositions.celestial.AstronomySettings;
import studio.mnohrato.realcelestialpositions.celestial.CelestialSettings;
import studio.mnohrato.realcelestialpositions.season.Angles;
import studio.mnohrato.realcelestialpositions.season.SeasonAPIHelper;

/// ### 真实天球朝向（客户端渲染专用）
///
/// 原版把太阳、月亮和星空都塞进同一串姿态旋转里：
///
/// ```java
/// poseStack.mulPose(Axis.YP.rotationDegrees(-90.0F));
/// poseStack.mulPose(Axis.XP.rotationDegrees(level.getTimeOfDay(partialTick) * 360.0F));
/// ```
///
/// 这两次旋转只能让太阳沿着「正东 - 天顶 - 正西」这个固定竖直平面移动。本模组用
/// 一个完整的四元数 `skyRotation` 取代它们，使局部 `+Y` 指向
/// {@link Angles#getSun} 给出的真实太阳方向，同时让星空绕真实天极做周日运动。
///
/// `skyRotation` 由两段组成：
///
/// ```text
/// skyRotation = R(天极, -时角) · R((0,1,0) → 正午太阳方向)
/// ```
///
/// 第一段绕天极（正北方向、高度角等于纬度）旋转时角，第二段把局部 `+Y` 先对准
/// 正午那一刻的太阳。因为 `R(天极, -H) · 正午太阳方向` 恒等于任意时刻的真实太阳
/// 方向，所以 `skyRotation · (0,1,0)` 始终等于 `Angles.getSun` 的结果。
///
/// 这里把这段计算从 {@link studio.mnohrato.realcelestialpositions.mixin.client.LevelRendererMixin}
/// 抽出来，是因为它现在有三个使用者，而三者必须得到**逐位相同**的结果：
///
/// - 原版太阳/月亮/星空四边形（`LevelRenderer#renderSky` 的姿态栈）；
/// - Oculus 的天体 uniform（`sunPosition` / `moonPosition` / `shadowLightPosition`）；
/// - Oculus 的阴影相机（`ShadowMatrices#createBaselineModelViewMatrix`）。
///
/// 只要这三处用的不是同一个矩阵，光影绘制出来的太阳就会和原版画出来的太阳错开，
/// 也就是常见的「两个太阳」。
public final class RealCelestialRotation
{
	private static final long TICKS_PER_DAY = 24000L;
	private static final double TAU = Math.PI * 2.0D;
	
	/// 判定「方向正好是天顶/天底」的阈值，避免旋转轴退化成零向量
	private static final float DEGENERATE_EPSILON = 1.0E-5F;
	
	private RealCelestialRotation( ) { }
	
	/// #### 计算本帧的天球朝向
	///
	/// @param level      当前世界
	/// @param observerZ  观测者所在的世界坐标 Z（决定纬度）
	/// @param partialTick 本帧的插值进度，用于让太阳在两次游戏刻之间平滑移动
	/// @return 把局部 `+Y` 转到真实太阳方向的旋转
	@NotNull
	public static Quaternionf compute( @NotNull ClientLevel level, double observerZ, float partialTick )
	{
		AstronomySettings settings = CelestialSettings.of( level );
		
		double year = SeasonAPIHelper.getTimeInYear( level ) + settings.seasonPhaseOffset( );
		if( !Double.isFinite( year ) ) year = 0.0D;
		
		// 0 为早上 6:00，0.25 为正午，0.5 为 18:00
		double day = ( ( level.getDayTime( ) % TICKS_PER_DAY ) + partialTick ) / ( double )TICKS_PER_DAY;
		double latitude = settings.latitude( observerZ );
		double axialTilt = settings.axialTilt( );
		if( !Double.isFinite( latitude ) ) latitude = 0.0D;
		if( !Double.isFinite( axialTilt ) ) axialTilt = 0.0D;
		
		// 与 Angles.getSun 内部一致：时角 H = 2π·day - π/2，正午时为 0
		double hourAngle = TAU * day - Math.PI * 0.5D;
		
		// 正午（时角为 0）时的太阳方向，只取决于赤纬和观测者纬度
		Vec3 noonDirection = Angles.toDirection( Angles.getSun( year, 0.25D, latitude, axialTilt ) );
		Quaternionf noonRotation = fromUpTo( noonDirection );
		
		// 再绕天极旋转时角，就得到任意时刻的天球朝向。
		// 天极位于正北方向、高度角等于纬度处：(0, sin φ, -cos φ)。
		float latitudeRadians = ( float )Math.toRadians( latitude );
		Vector3f pole = new Vector3f( 0.0F, Mth.sin( latitudeRadians ), -Mth.cos( latitudeRadians ) );
		
		return new Quaternionf( ).rotationAxis( ( float )-hourAngle, pole ).mul( noonRotation );
	}
	
	/// #### 本帧的真实太阳方向（世界空间单位向量）
	///
	/// 与 {@link #compute} 等价，但直接走 {@link Angles#getSun} 的正弦/余弦公式，
	/// 便于只需要方向本身（例如阴影相机）的调用方。
	///
	/// @param level       当前世界
	/// @param observerZ   观测者所在的世界坐标 Z
	/// @param partialTick 本帧的插值进度
	/// @return `+X` 为正东、`+Z` 为正南的世界空间单位向量
	@NotNull
	public static Vec3 sunDirection( @NotNull ClientLevel level, double observerZ, float partialTick )
	{
		AstronomySettings settings = CelestialSettings.of( level );
		
		double year = SeasonAPIHelper.getTimeInYear( level ) + settings.seasonPhaseOffset( );
		if( !Double.isFinite( year ) ) year = 0.0D;
		
		double day = ( ( level.getDayTime( ) % TICKS_PER_DAY ) + partialTick ) / ( double )TICKS_PER_DAY;
		double latitude = settings.latitude( observerZ );
		double axialTilt = settings.axialTilt( );
		if( !Double.isFinite( latitude ) ) latitude = 0.0D;
		if( !Double.isFinite( axialTilt ) ) axialTilt = 0.0D;
		
		return Angles.toDirection( Angles.getSun( year, day, latitude, axialTilt ) );
	}
	
	/// #### 观测者当前纬度
	///
	/// 与 {@link #compute} 使用同一份 {@link AstronomySettings}，供需要单独发布
	/// 天极方向的光影 uniform 使用。
	///
	/// @param level     当前世界
	/// @param observerZ 观测者所在的世界坐标 Z
	/// @return 纬度（度），北半球为正
	public static double latitude( @NotNull ClientLevel level, double observerZ )
	{
		return CelestialSettings.of( level ).latitude( observerZ );
	}
	
	/// #### 把局部 `+Y` 轴转到指定方向的最短旋转
	///
	/// 不引入额外的滚转角，画太阳/月亮这样的圆盘时最自然。
	///
	/// @param direction 目标方向，会被当作单位向量使用
	/// @return 最短旋转
	@NotNull
	public static Quaternionf fromUpTo( @NotNull Vec3 direction )
	{
		float y = ( float )Mth.clamp( direction.y, -1.0D, 1.0D );
		
		// 正上方 / 正下方是退化情况：旋转轴可以是任意水平方向
		if( y >= 1.0F - DEGENERATE_EPSILON ) return new Quaternionf( );
		if( y <= -1.0F + DEGENERATE_EPSILON ) return new Quaternionf( ).rotationX( ( float )Math.PI );
		
		// 旋转轴 = (0, 1, 0) × direction = (direction.z, 0, -direction.x)
		Vector3f axis = new Vector3f( ( float )direction.z, 0.0F, ( float )-direction.x );
		axis.normalize( );
		
		return new Quaternionf( ).rotationAxis( ( float )Math.acos( y ), axis );
	}
}
