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

package studio.mnohrato.realcelestialpositions.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import studio.mnohrato.realcelestialpositions.client.SkyTimeMapper;
import studio.mnohrato.realcelestialpositions.compat.OculusCompat;
import studio.mnohrato.realcelestialpositions.config.RCPClientConfig;
import studio.mnohrato.realcelestialpositions.season.Angles;
import studio.mnohrato.realcelestialpositions.season.SeasonAPIHelper;

/// ### 太阳和月亮的真实位置
///
/// 原版把所有天体（太阳、月亮、星空）都放在同一个姿态里绘制，`renderSky` 中对应的
/// 只有下面两次旋转：
///
/// ```java
/// poseStack.mulPose(Axis.YP.rotationDegrees(-90.0F));
/// poseStack.mulPose(Axis.XP.rotationDegrees(level.getTimeOfDay(partialTick) * 360.0F));
/// ```
///
/// 这两次旋转只能让太阳沿着「正东 - 天顶 - 正西」这一个竖直平面移动，既没有方位角，
/// 也没有随季节变化的赤纬，所以既不可能有南半球倾斜的日轨，也不可能有极昼和极夜。
///
/// 因此这里不重写整段 `renderSky`，只把第二次旋转（原版的时间角）替换成由
/// {@link Angles#getSun} 计算出的完整天球朝向。第一次旋转 `YP(-90)` 会在替换时被抵消：
///
/// ```text
/// 姿态 = 原姿态 · R_y(-90) · R_y(90) · R_true = 原姿态 · R_true
/// ```
///
/// 这样太阳画在 `R_true · (0, 1, 0)` 的方向上，月亮仍然画在 `y = -100`，
/// 于是自动落在太阳的对跖点。
///
/// 星空和原版一样与太阳共用同一个天球姿态，但旋转轴从原版固定的 Z 轴变成了
/// 真实的天极（高度角等于纬度），因此星空也会跟随真实的周日运动。
/// 天空球颜色、星星亮度等仍然完全由原版逻辑决定，只是它们读到的时间角被换成了
/// 与真实太阳高度角对应的值，见
/// {@link studio.mnohrato.realcelestialpositions.client.SkyTimeMapper}。
/// 日出/日落光晕的颜色由同一套逻辑决定，朝向则另外按真实方位角旋转
/// （见 {@link #realcelestialpositions$sunriseGlowAngle}），否则它只会在正东/正西出现。
@Mixin(
	value = LevelRenderer.class
)
public class LevelRendererMixin
{
	@Unique
	private static final long TICKS_PER_DAY = 24000L;
	@Unique
	private static final double REAL_CELESTIAL_POSITIONS$TAU = Math.PI * 2.0D;
	
	@Shadow
	private ClientLevel level;
	
	/// 本帧是否真的用真实位置替换原版旋转
	@Unique
	private boolean realcelestialpositions$realPositions;
	
	/// 把局部 +Y 轴转到真实太阳方向的旋转
	@Unique
	private Quaternionf realcelestialpositions$skyRotation;
	
	/// 每帧开始时计算一次太阳朝向。放在 `renderSky` 的 HEAD 里，是因为需要拿到
	/// 本次渲染真正的 `partialTick`（暂停时 `Minecraft#getFrameTime` 并不准确）。
	@Inject(
		method = "renderSky(Lcom/mojang/blaze3d/vertex/PoseStack;Lorg/joml/Matrix4f;FLnet/minecraft/client/Camera;ZLjava/lang/Runnable;)V",
		at = @At(
			value = "HEAD"
		)
	)
	private void realcelestialpositions$prepareCelestialRotation(
		PoseStack poseStack,
		Matrix4f matrix,
		float partialTick,
		Camera camera,
		boolean isFoggy,
		Runnable runnable,
		CallbackInfo ci
	)
	{
		this.realcelestialpositions$realPositions = false;
		this.realcelestialpositions$skyRotation = null;
		
		ClientLevel level = this.level;
		if( level == null ) return;
		
		// 只有常规天空（主世界）才有太阳
		if( level.effects( ).skyType( ) != DimensionSpecialEffects.SkyType.NORMAL ) return;
		if( !RCPClientConfig.enabled( ) ) return;
		if( RCPClientConfig.shaderPackFallback( ) && OculusCompat.isShaderPackActive( ) ) return;
		
		this.realcelestialpositions$skyRotation = realcelestialpositions$computeSkyRotation( level, camera, partialTick );
		this.realcelestialpositions$realPositions = true;
	}
	
	/// 替换原版的 `poseStack.mulPose(Axis.XP.rotationDegrees(getTimeOfDay(partialTick) * 360.0F))`。
	///
	/// `@Slice` 把查找范围限制在「取时间角」到「绑定太阳贴图」之间，
	/// 这样既不会碰到日出/落光晕里的三次旋转，也不会被其它模组插入的旋转干扰。
	@Redirect(
		method = "renderSky(Lcom/mojang/blaze3d/vertex/PoseStack;Lorg/joml/Matrix4f;FLnet/minecraft/client/Camera;ZLjava/lang/Runnable;)V",
		at = @At(
			value = "INVOKE",
			target = "Lcom/mojang/blaze3d/vertex/PoseStack;mulPose(Lorg/joml/Quaternionf;)V"
		),
		slice = @Slice(
			from = @At(
				value = "INVOKE:LAST",
				target = "Lnet/minecraft/client/multiplayer/ClientLevel;getTimeOfDay(F)F"
			),
			to = @At(
				value = "FIELD",
				target = "Lnet/minecraft/client/renderer/LevelRenderer;SUN_LOCATION:Lnet/minecraft/resources/ResourceLocation;",
				opcode = Opcodes.GETSTATIC
			)
		)
	)
	private void applyRealCelestialRotation( PoseStack poseStack, Quaternionf vanillaRotation )
	{
		if( !this.realcelestialpositions$realPositions )
		{
			// 未启用（或正在使用光影）时保持原版行为
			poseStack.mulPose( vanillaRotation );
			return;
		}
		
		// 原版在此之前已经乘过 YP(-90)，先用 YP(90) 抵消，再乘真实朝向
		poseStack.mulPose( Axis.YP.rotationDegrees( 90.0F ) );
		poseStack.mulPose( this.realcelestialpositions$skyRotation );
	}
	
	/// 日出/日落光晕的颜色由 `getSunriseColor` 根据原版时间角决定，这里同样换成
	/// 与真实太阳高度角对应的时刻。否则极昼/极夜时会出现“太阳已经偏到别处，
	/// 地平线却仍在按游戏刻发红”的错位。
	///
	/// 注意这里只改 `getSunriseColor` 的参数，而不是把 `renderSky` 里的
	/// `getTimeOfDay` 调用重定向掉：后面的太阳姿态取决于那次调用，
	/// {@link #applyRealCelestialRotation} 的 slice 也以它为锚点。
	@ModifyArg(
		method = "renderSky(Lcom/mojang/blaze3d/vertex/PoseStack;Lorg/joml/Matrix4f;FLnet/minecraft/client/Camera;ZLjava/lang/Runnable;)V",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/DimensionSpecialEffects;getSunriseColor(FF)[F"
		),
		index = 0
	)
	private float realcelestialpositions$mapSunriseColorTime( float timeOfDay )
	{
		return SkyTimeMapper.mapTimeOfDay( this.level );
	}
	
	/// #### 让日出/日落光晕跟随真实太阳方位角
	///
	/// 原版把光晕画在一个水平圆盘上，最亮的中心点在局部坐标 `(0, 100, 0)`，
	/// 再用 `f3` 给圆盘定向，使它只可能落在正东或正西：
	///
	/// ```java
	/// float f3 = Mth.sin(this.level.getSunAngle(partialTick)) < 0.0F ? 180.0F : 0.0F;
	/// ...
	/// p_202424_.mulPose(Axis.ZP.rotationDegrees(f3));
	/// p_202424_.mulPose(Axis.ZP.rotationDegrees(90.0F));
	/// ```
	///
	/// 两次 Z 旋转合成 `Rz(f3 + 90°)`，会把中心点转到
	/// `(-sin(f3 + 90°), 0, cos(f3 + 90°))`；而真实太阳的水平方向是
	/// `(-cos 方位角, 0, -sin 方位角)`。所以只要让 `f3` 等于真实方位角，
	/// 光晕中心就会落在太阳脚下；正东（180°）和正西（0°）恰好还原原版。
	///
	/// 这里只替换传给 `Axis.ZP.rotationDegrees` 的角度，不动姿态栈的其它旋转。
	/// `@Slice` 把查找范围限制在 `getSunriseColor` 到太阳组的 `Axis.YP` 之间，
	/// 于是 `ordinal = 1` 正好是光晕块里的第二个 `rotationDegrees`，
	/// 也就是吃 `f3` 的那一次。
	@ModifyArg(
		method = "renderSky(Lcom/mojang/blaze3d/vertex/PoseStack;Lorg/joml/Matrix4f;FLnet/minecraft/client/Camera;ZLjava/lang/Runnable;)V",
		at = @At(
			value = "INVOKE",
			target = "Lcom/mojang/math/Axis;rotationDegrees(F)Lorg/joml/Quaternionf;",
			ordinal = 1
		),
		slice = @Slice(
			from = @At(
				value = "INVOKE",
				target = "Lnet/minecraft/client/renderer/DimensionSpecialEffects;getSunriseColor(FF)[F"
			),
			to = @At(
				value = "FIELD",
				target = "Lcom/mojang/math/Axis;YP:Lcom/mojang/math/Axis;",
				opcode = Opcodes.GETSTATIC
			)
		),
		index = 0
	)
	private float realcelestialpositions$sunriseGlowAngle( float vanillaAngle )
	{
		float azimuth = SkyTimeMapper.sunAzimuth( this.level );
		if( !this.realcelestialpositions$realPositions || Float.isNaN( azimuth ) )
		{
			// 未启用（或正在使用光影）时保持原版的正东/正西
			return vanillaAngle;
		}
		
		return azimuth;
	}
	
	@Unique
	private static Quaternionf realcelestialpositions$computeSkyRotation( ClientLevel level, Camera camera, float partialTick )
	{
		double year = SeasonAPIHelper.getTimeInYear( level ) + RCPClientConfig.seasonPhaseOffset( );
		if( !Double.isFinite( year ) ) year = 0.0D;
		
		// 0 为早上 6:00，0.25 为正午，0.5 为 18:00
		double day = ( ( level.getDayTime( ) % TICKS_PER_DAY ) + partialTick ) / ( double )TICKS_PER_DAY;
		double latitude = RCPClientConfig.latitude( camera.getPosition( ).z );
		double axialTilt = RCPClientConfig.axialTilt( );
		if( !Double.isFinite( latitude ) ) latitude = 0.0D;
		if( !Double.isFinite( axialTilt ) ) axialTilt = 0.0D;
		
		// 与 Angles.getSun 内部一致：时角 H = 2π·day - π/2，正午时为 0
		double hourAngle = REAL_CELESTIAL_POSITIONS$TAU * day - Math.PI * 0.5D;
		
		// 正午（时角为 0）时的太阳方向，只取决于赤纬和观测者纬度
		Vec3 noonDirection = Angles.toDirection( Angles.getSun( year, 0.25D, latitude, axialTilt ) );
		Quaternionf noonRotation = realcelestialpositions$rotationFromUpTo( noonDirection );
		
		// 再绕天极旋转时角，就得到任意时刻的天球朝向。
		// 天极位于正北方向、高度角等于纬度处：(0, sin φ, -cos φ)；
		// 由于 R(天极, -H) · (正午太阳方向) 恒等于 Angles.getSun(year, day, ...)，
		// 太阳仍会落在 getSun 给出的方向上，而星空则会绕天极旋转。
		float latitudeRadians = ( float )Math.toRadians( latitude );
		Vector3f pole = new Vector3f( 0.0F, Mth.sin( latitudeRadians ), -Mth.cos( latitudeRadians ) );
		
		return new Quaternionf( ).rotationAxis( ( float )-hourAngle, pole ).mul( noonRotation );
	}
	
	/// #### 把局部 +Y 轴转到指定方向的最短旋转
	///
	/// 不引入额外的滚转角，画太阳/月亮这样的圆盘时最自然。
	@Unique
	private static Quaternionf realcelestialpositions$rotationFromUpTo( @NotNull Vec3 direction )
	{
		float y = ( float )Mth.clamp( direction.y, -1.0D, 1.0D );
		
		// 正上方 / 正下方是退化情况
		if( y >= 1.0F - 1.0E-5F ) return new Quaternionf( );
		if( y <= -1.0F + 1.0E-5F ) return new Quaternionf( ).rotationX( ( float )Math.PI );
		
		// 旋转轴 = (0, 1, 0) × direction = (direction.z, 0, -direction.x)
		Vector3f axis = new Vector3f( ( float )direction.z, 0.0F, ( float )-direction.x );
		axis.normalize( );
		
		return new Quaternionf( ).rotationAxis( ( float )Math.acos( y ), axis );
	}
}
