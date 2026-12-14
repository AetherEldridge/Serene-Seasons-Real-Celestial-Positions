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

import net.minecraft.world.level.Level;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.NotNull;
import studio.mnohrato.realcelestialpositions.SSRealCelestialPositions;

/// ### 世界生命周期
///
/// 每次创建或加载一个世界时，都尝试从通用配置读取一份天文设置，
/// 这样新世界不会沿用上一个世界（或旧配置）的快照。
@Mod.EventBusSubscriber(
	modid = SSRealCelestialPositions.MOD_ID,
	bus = Mod.EventBusSubscriber.Bus.FORGE
)
public final class CelestialWorldEvents
{
	private CelestialWorldEvents( ) { }
	
	@SubscribeEvent
	public static void onLevelLoad( @NotNull LevelEvent.Load event )
	{
		if( !( event.getLevel( ) instanceof Level level ) ) return;
		
		CelestialSettings.load( level );
		
		SSRealCelestialPositions.LOGGER.debug(
			"Loaded celestial settings for {}: {}",
			level.dimension( ).location( ),
			CelestialSettings.of( level )
		);
	}
	
	@SubscribeEvent
	public static void onLevelUnload( @NotNull LevelEvent.Unload event )
	{
		if( event.getLevel( ) instanceof Level level ) CelestialSettings.forget( level );
	}
}
