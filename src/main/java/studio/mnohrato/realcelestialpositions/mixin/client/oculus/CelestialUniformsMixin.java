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

package studio.mnohrato.realcelestialpositions.mixin.client.oculus;

import net.irisshaders.iris.uniforms.CapturedRenderingState;
import net.irisshaders.iris.uniforms.CelestialUniforms;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import studio.mnohrato.realcelestialpositions.celestial.SkyTimeMapper;
import studio.mnohrato.realcelestialpositions.client.ClientSkyTimeMapper;
import studio.mnohrato.realcelestialpositions.client.RealCelestialRotation;
import studio.mnohrato.realcelestialpositions.compat.OculusCompat;

/// ### 让 Oculus 的天体 uniform 跟随真实天文位置
///
/// Oculus 原本把 `sunAngle` / `sunPosition` 这些 uniform 严格按原版的两个旋转算出来：
///
/// ```text
/// world = R_y(-90°) · R_z(sunPathRotation) · R_x(skyAngle · 360°) · (0, 1, 0)
/// ```
///
/// 由于 `skyAngle` 只是一个标量，这个式子能描述的太阳轨迹**必定是一个经过世界南北轴
/// （`±Z`）的大圆**——也就是「正东 - 天顶 - 正西」，最多被 `sunPathRotation` 整体
/// 倾斜一下。这正是光影里那个太阳永远只在正东/正西附近的原因：不管 `getSkyAngle`
/// 返回什么，`sunPosition` 都不可能带赤纬，也就到不了真实日轨上。
///
/// 所以这里分成两件事：
///
/// 1. **标量 uniform 继续“借用”原版的角度**：`getSkyAngle` 返回与真实太阳**高度角**
///    对应的原版时间角（{@link SkyTimeMapper#mapTimeOfDay}）。这样 `sunAngle`、
///    `shadowAngle` 以及 Oculus 的 `isDay()` 仍然是“太阳有多高”的正确度量，
///    光影里所有依赖高度角的渐变、亮度、极昼/极夜判定都能正常工作。
/// 2. **矢量 uniform 改成真实方向**：`sunPosition` / `moonPosition` /
///    `shadowLightPosition` 直接由天球朝向计算，见 {@link #getCelestialPosition}。
///    这类 uniform 带三个分量，可以完整表达赤纬和方位角。
///
/// 第 2 点只有在光影包**真的读取 `sunPosition` 家族**时才有效。像 Complementary
/// Unbound 那样用 `sunAngle` 自己反推太阳方向的包（其 `lib/util/commonFunctions.glsl`
/// 里的 `GetSunVector()`），仍然只能落在那个大圆上——这不是本模组的 bug，
/// 而是单个标量 uniform 的信息量所限，除非修改光影包本身。
///
/// 另外，为了让“画出来的太阳”和“参与光照的太阳”是同一个，还必须把 Oculus 插入
/// 原版天空姿态的那次 `ZP(sunPathRotation)` 抵消掉，见
/// {@link studio.mnohrato.realcelestialpositions.mixin.client.LevelRendererMixin#applyRealCelestialRotation}。
@Mixin(
	value = CelestialUniforms.class
)
public class CelestialUniformsMixin
{
	@Shadow(
		remap = false
	)
	private static ClientLevel getWorld( )
	{
		throw new UnsupportedOperationException( "Implemented via mixin" );
	}
	
	/// #### 记录光影包声明的 `sunPathRotation`
	///
	/// Oculus 会把它插进原版天空的姿态里，本模组需要拿到同一个值才能抵消掉。
	/// 这个字段没有 getter，只有构造函数拿得到，所以在构造结束时抄一份给
	/// {@link OculusCompat}。
	@Inject(
		method = "<init>",
		at = @At(
			value = "RETURN"
		),
		remap = false
	)
	private void captureSunPathRotation( float sunPathRotation, @NotNull CallbackInfo ci )
	{
		OculusCompat.captureSunPathRotation( sunPathRotation );
	}
	
	/// #### 把原版时间角换成与真实太阳高度角对应的值
	///
	/// 返回值与 `ClientLevel#getTimeOfDay` 完全同义（`0` 正午、`0.25` 日落），
	/// 只是把 `cos(2π · t)` 从“原版游戏刻对应的高度”换成“真实太阳高度”。
	/// `sunAngle` / `shadowAngle` / `isDay()` 都由它派生，因此极昼极夜会自动正确。
	@Inject(
		method = "getSkyAngle",
		at = @At(
			value = "HEAD"
		),
		remap = false,
		cancellable = true
	)
	private static void getSkyAngle( @NotNull CallbackInfoReturnable< Float > cir )
	{
		cir.setReturnValue( SkyTimeMapper.mapTimeOfDay( getWorld( ) ) );
	}
	
	/// #### 用真实天球朝向替换 `sunPosition` / `moonPosition` / `shadowLightPosition`
	///
	/// 这三个 uniform 都走同一个私有方法 `getCelestialPosition(float y)`，所以只需要
	/// 在这里返回 `gbufferModelView · R_true · (0, y, 0)`：
	///
	/// - `y = 100` 是太阳，`y = -100` 是月亮（与原版一样互为对跖点）；
	/// - `R_true` 与 `LevelRendererMixin` 替换姿态时用的是同一个
	///   {@link RealCelestialRotation#compute}，因此 uniform 与屏幕上画出来的太阳
	///   逐位一致——这正是消除「双太阳」的关键。
	///
	/// `partialTick` 取 `CapturedRenderingState#getTickDelta`，与 `renderSky` 收到的
	/// 是同一个值。
	@Inject(
		method = "getCelestialPosition",
		at = @At(
			value = "HEAD"
		),
		remap = false,
		cancellable = true
	)
	private void getCelestialPosition( float y, @NotNull CallbackInfoReturnable< Vector4f > cir )
	{
		ClientLevel level = realcelestialpositions$level( );
		if( level == null ) return;
		
		Quaternionf rotation = realcelestialpositions$currentRotation( level );
		
		Vector4f position = new Vector4f( 0.0F, y, 0.0F, 0.0F );
		new Matrix4f( CapturedRenderingState.INSTANCE.getGbufferModelView( ) ).rotate( rotation ).transform( position );
		
		cir.setReturnValue( position );
	}
	
	/// #### 世界空间的太阳/月亮方向也换成真实方向
	///
	/// `getShadowLightPositionInWorldSpace` 不乘 `gbufferModelView`，`ShadowRenderer`
	/// 直接拿它去决定阴影视锥的朝向和剔除。如果这里仍然返回那个大圆上的位置，
	/// 阴影就会和 `sunPosition`（真实方向）对不上。
	@Inject(
		method = "getCelestialPositionInWorldSpace",
		at = @At(
			value = "HEAD"
		),
		remap = false,
		cancellable = true
	)
	private void getCelestialPositionInWorldSpace( float y, @NotNull CallbackInfoReturnable< Vector4f > cir )
	{
		ClientLevel level = realcelestialpositions$level( );
		if( level == null ) return;
		
		Quaternionf rotation = realcelestialpositions$currentRotation( level );
		
		Vector4f position = new Vector4f( 0.0F, y, 0.0F, 0.0F );
		new Matrix4f( ).rotate( rotation ).transform( position );
		
		cir.setReturnValue( position );
	}
	
	/// #### 当前正在渲染的世界，若本模组不接管天空则返回 `null`
	///
	/// 这里刻意不用 `getWorld()`（`Objects.requireNonNull`）：位置 uniform 可能在
	/// 世界切换的瞬间被解析一次，此时宁可交还 Oculus 的原值也不要抛异常。
	@Nullable
	@Unique
	private static ClientLevel realcelestialpositions$level( )
	{
		ClientLevel level = Minecraft.getInstance( ).level;
		if( level == null ) return null;
		
		return ClientSkyTimeMapper.isActive( level ) ? level : null;
	}
	
	/// 两个位置 uniform 共享的本帧天球朝向
	@NotNull
	@Unique
	private static Quaternionf realcelestialpositions$currentRotation( @NotNull ClientLevel level )
	{
		return RealCelestialRotation.compute(
			level,
			ClientSkyTimeMapper.observerZ( level ),
			CapturedRenderingState.INSTANCE.getTickDelta( )
		);
	}
}
