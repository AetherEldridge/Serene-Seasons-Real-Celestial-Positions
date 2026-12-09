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

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import org.jetbrains.annotations.NotNull;
import studio.mnohrato.realcelestialpositions.SSRealCelestialPositions;

/// ### 暂时不做通用内容
///
/// 似乎能用（？）
///
/// 有时间了就把服务端逻辑加上罢！！！ヽ(✿ﾟ▽ﾟ)ノ
@Mod.EventBusSubscriber(
	modid = SSRealCelestialPositions.MOD_ID,
	bus = Mod.EventBusSubscriber.Bus.MOD
)
public class RCPCommonConfig
{
	private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder( );
	private static final ForgeConfigSpec SPEC = BUILDER.build( );
	
	public static ForgeConfigSpec spec( )
	{
		return SPEC;
	}
	
	@SubscribeEvent
	static void onLoad( @NotNull ModConfigEvent event )
	{
		if( event.getConfig( ).getType( ) != ModConfig.Type.COMMON ) { }
		// todo!!!
	}
}
