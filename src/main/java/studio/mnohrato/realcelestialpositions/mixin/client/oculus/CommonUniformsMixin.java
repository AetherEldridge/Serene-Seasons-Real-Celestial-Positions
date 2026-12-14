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

import net.irisshaders.iris.gl.uniform.UniformHolder;
import net.irisshaders.iris.shaderpack.IdMap;
import net.irisshaders.iris.shaderpack.properties.PackDirectives;
import net.irisshaders.iris.uniforms.CommonUniforms;
import net.irisshaders.iris.uniforms.FrameUpdateNotifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import studio.mnohrato.realcelestialpositions.client.compat.RcpShaderUniforms;

import static net.irisshaders.iris.gl.uniform.UniformUpdateFrequency.PER_FRAME;

/// ### 向光影程序注册 RCP 的天文 uniform
///
/// Iris 的 `CommonUniforms#addNonDynamicUniforms` 是所有着色器程序（以及自定义
/// uniform 的输入表）注册非动态 uniform 的唯一入口。在这里追加一组 `rcp*` uniform，
/// 光影包只要声明同名变量就能读取，不需要 EuphoriaPatcher 那种语法树补丁。
///
/// 具体字段和坐标约定见 {@link RcpShaderUniforms}。这里只做注册，取值逻辑全部在
/// 那个类里，便于在没有 Oculus 的环境下单独审查和测试。
///
/// 这些 uniform 是**追加**的：不会覆盖 `sunAngle`、`sunPosition` 等原版 / Iris
/// uniform，旧光影包即使完全不认识它们也不会受到影响。
@Mixin(
	value = CommonUniforms.class
)
public class CommonUniformsMixin
{
	@Inject(
		method = "addNonDynamicUniforms",
		at = @At(
			value = "TAIL"
		),
		remap = false
	)
	private static void realcelestialpositions$addAstronomyUniforms(
		UniformHolder uniforms,
		IdMap idMap,
		PackDirectives directives,
		FrameUpdateNotifier updateNotifier,
		CallbackInfo ci
	)
	{
		uniforms
			.uniform1f( PER_FRAME, "rcpEnabled", RcpShaderUniforms::enabled )
			.uniform3f( PER_FRAME, "rcpSunDir", RcpShaderUniforms::sunDirection )
			.uniform3f( PER_FRAME, "rcpMoonDir", RcpShaderUniforms::moonDirection )
			.uniform3f( PER_FRAME, "rcpCelestialPole", RcpShaderUniforms::celestialPole )
			.uniformMatrix( PER_FRAME, "rcpSkyRotation", RcpShaderUniforms::skyRotation )
			.uniform1f( PER_FRAME, "rcpSunAltitude", RcpShaderUniforms::sunAltitude )
			.uniform1f( PER_FRAME, "rcpSunAzimuth", RcpShaderUniforms::sunAzimuth );
	}
}
