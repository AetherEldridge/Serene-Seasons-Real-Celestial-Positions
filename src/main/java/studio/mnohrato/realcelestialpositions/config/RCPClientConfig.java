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

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import org.jetbrains.annotations.NotNull;
import studio.mnohrato.realcelestialpositions.SSRealCelestialPositions;

/// ### 客户端专属的渲染设置
///
/// 天文规律本身已经移到 {@link RCPCommonConfig}，因为服务端的亮度与生物生成也
/// 需要这些值。这里只保留无法在专用服务端上生效、也不应该影响游戏机制的选项。
@Mod.EventBusSubscriber(
	modid = SSRealCelestialPositions.MOD_ID,
	bus = Mod.EventBusSubscriber.Bus.MOD,
	value = Dist.CLIENT
)
public class RCPClientConfig
{
	private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder( );
	
	private static final ForgeConfigSpec SPEC;
	
	public static final ForgeConfigSpec.BooleanValue SHADER_PACK_FALLBACK;
	public static final ForgeConfigSpec.BooleanValue AUTO_INSTALL_BUILT_IN_SHADER;
	
	static
	{
		BUILDER.comment(
			"光影包相关设置。",
			"Shaderpack options."
		).push( "shaders" );
		
		SHADER_PACK_FALLBACK = BUILDER.comment(
			"检测到 Oculus / Iris 正在使用光影包时，交还原版渲染。",
			"光影包有自己的一套太阳位置与光照计算，接管天空姿态时必须同时改写",
			"Oculus 的天体 uniform 和阴影相机，否则可见太阳会与阴影、光照不一致。",
			"关闭这个选项后本模组会一并接管那两处（见 CelestialUniformsMixin、",
			"ShadowMatricesMixin）；但只用 sunAngle 反推太阳方向的光影包仍然只能",
			"沿着光影包自己的大圆运动。",
			"需要真实方向的光影包可以读取本模组提供的 rcp* uniform（rcpSunDir、",
			"rcpSkyRotation 等），详见 docs/shader-compat.md（此文件当前版本暂未写成）。",
			"这个选项只影响客户端的天空渲染，不会关闭服务端的亮度与生物生成机制。",
			"Fall back to vanilla rendering while an Oculus / Iris shader pack is active.",
			"Shader packs compute the sun position and lighting on their own, so taking over",
			"the sky pose requires also rewriting Oculus' celestial uniforms and shadow camera,",
			"or shadows and lighting will disagree with the visible sun.",
			"This only affects client-side sky rendering; server-side brightness and spawning stay active."
		).define( "shaderPackFallback", true );
		
		AUTO_INSTALL_BUILT_IN_SHADER = BUILDER.comment(
			"是否要在每次游戏启动时自动安装内置光影包。",
			"Whether to install the built-in shaders every time the game is launched."
		).define( "autoInstallBuiltInShader", false );
		
		BUILDER.pop( );
		
		SPEC = BUILDER.build( );
	}
	
	@SubscribeEvent
	public static void onLoad( @NotNull ModConfigEvent event )
	{
		if( event.getConfig( ).getSpec( ) != SPEC ) return;
		if( !AUTO_INSTALL_BUILT_IN_SHADER.get( ) ) return;
		try
		{
			ShaderPacksInstaller.install( );
		}
		catch( Throwable thw )
		{
			SSRealCelestialPositions.LOGGER.warn( "Unable to install the built-in shader", thw );
		}
	}
	
	@NotNull
	public static ForgeConfigSpec spec( )
	{
		return SPEC;
	}
	
	public static boolean shaderPackFallback( )
	{
		if( !SPEC.isLoaded( ) ) return true;
		
		try
		{
			return SHADER_PACK_FALLBACK.get( );
		}
		catch( IllegalStateException e )
		{
			return true;
		}
	}
}
