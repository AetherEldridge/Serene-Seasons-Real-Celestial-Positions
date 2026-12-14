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

import com.mojang.blaze3d.vertex.PoseStack;
import net.irisshaders.iris.shadows.ShadowMatrices;
import net.irisshaders.iris.uniforms.CapturedRenderingState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import org.jetbrains.annotations.NotNull;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import studio.mnohrato.realcelestialpositions.client.ClientSkyTimeMapper;
import studio.mnohrato.realcelestialpositions.client.RealCelestialRotation;

/// ### 让阴影相机也跟随真实太阳方向
///
/// Oculus 的阴影相机同样是“按原版那两个旋转”摆出来的：
///
/// ```java
/// // ShadowMatrices#createBaselineModelViewMatrix
/// target.last().pose().translate(0.0f, 0.0f, -100.0f);
/// target.mulPose(Axis.XP.rotationDegrees(90.0F));
/// target.mulPose(Axis.ZP.rotationDegrees(skyAngle * -360.0f));
/// target.mulPose(Axis.XP.rotationDegrees(sunPathRotation));
/// ```
///
/// 它只从 `shadowAngle`（一个标量）里反推出 `skyAngle`，所以阴影相机同样被锁在
/// 「正东 - 天顶 - 正西」那个大圆上。如果只改
/// {@link CelestialUniformsMixin} 里的 `sunPosition` / `shadowLightPosition` 而放着
/// 这里不管，就会出现「光照方向指向真实太阳，阴影却是按大圆投影的」——
/// 比原来更糟。
///
/// 因此这里整段接管 `createBaselineModelViewMatrix`，用与
/// {@link RealCelestialRotation#compute} 相同的天球朝向 `R_true` 来摆相机。
/// 阴影相机的约定是：世界点 `±100 · 太阳方向` 要落到局部 `(0, 0, ±100)`；
/// 又因为 `R_true · (0, 1, 0)` 就是太阳方向，所以
///
/// ```text
/// 白天：R_shadow = R_x(+90°) · R_true⁻¹
/// 夜晚：R_shadow = R_x(-90°) · R_true⁻¹   // 月亮的 +Y 是太阳的 -Y
/// ```
///
/// 两者都满足 `R_shadow · (太阳/月亮方向) = (0, 0, 1)`。沿光轴方向的滚转角在这里
/// 是任意的：着色器采样阴影时用的是同一份 `shadowModelView`，所以滚转只影响阴影
/// 贴图的网格对齐，不影响遮挡关系。这里让滚转与 `R_true` 保持一致，避免贴图
/// 每帧抖动。
@Mixin(
	value = ShadowMatrices.class
)
public class ShadowMatricesMixin
{
	@Inject(
		method = "createBaselineModelViewMatrix",
		at = @At(
			value = "HEAD"
		),
		remap = false,
		cancellable = true
	)
	private static void realcelestialpositions$createBaselineModelViewMatrix(
		@NotNull PoseStack target,
		float shadowAngle,
		float sunPathRotation,
		@NotNull CallbackInfo ci
	)
	{
		ClientLevel level = Minecraft.getInstance( ).level;
		if( level == null ) return;
		
		// 本模组没有接管天空时保持 Oculus 原本的阴影摆法
		if( !ClientSkyTimeMapper.isActive( level ) ) return;
		
		Quaternionf rotation = RealCelestialRotation.compute(
			level,
			ClientSkyTimeMapper.observerZ( level ),
			CapturedRenderingState.INSTANCE.getTickDelta( )
		);
		
		// 太阳方向就是 R_true · (0, 1, 0)，它的 y 分量决定此刻是白天还是黑夜
		Vector3f sunDirection = new Quaternionf( rotation ).transform( new Vector3f( 0.0F, 1.0F, 0.0F ) );
		boolean day = sunDirection.y >= 0.0F;
		
		float halfPi = ( float )( Math.PI * 0.5D );
		Quaternionf shadowRotation = new Quaternionf( )
			.rotationX( day ? halfPi : -halfPi )
			.mul( new Quaternionf( rotation ).conjugate( ) );
		
		target.last( ).normal( ).identity( );
		target.last( ).pose( ).identity( );
		target.last( ).pose( ).translate( 0.0F, 0.0F, -100.0F );
		target.mulPose( shadowRotation );
		
		ci.cancel( );
	}
}
