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
import org.jetbrains.annotations.NotNull;
import studio.mnohrato.realcelestialpositions.config.RCPCommonConfig;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/// ### 每个世界的天文设置快照
///
/// 通用配置在模组加载时就已读取，但天文计算发生在渲染线程、服务端线程以及
/// 生物生成等不同位置，反复访问 `ConfigValue` 既慢又可能在配置重载时读到不一致的
/// 值。因此每个世界第一次被访问时取一份 {@link AstronomySettings}，之后一直复用。
///
/// 快照在 {@link studio.mnohrato.realcelestialpositions.celestial.CelestialWorldEvents}
/// 收到 `LevelEvent.Load` 时主动创建；如果某个世界在事件触发前就被查询（例如
/// 服务端构造阶段），{@link #of} 也会按需创建。配置重载时缓存会被清空，下一次
/// 查询自然取到新值。
public final class CelestialSettings
{
	private static final Map< Level, AstronomySettings > SETTINGS = Collections.synchronizedMap( new WeakHashMap<>( ) );
	
	private CelestialSettings( ) { }
	
	/// #### 读取某个世界的天文设置
	///
	/// @param level 世界（客户端、内置服务端或专用服务端均可）
	/// @return 该世界的设置快照
	@NotNull
	public static AstronomySettings of( @NotNull Level level )
	{
		AstronomySettings settings = SETTINGS.get( level );
		if( settings != null ) return settings;
		
		settings = RCPCommonConfig.snapshot( );
		
		// 配置尚未加载时不缓存占位值，否则配置加载完成后会一直读到默认值
		if( RCPCommonConfig.isLoaded( ) ) SETTINGS.put( level, settings );
		
		return settings;
	}
	
	/// 世界创建时主动读取一次配置。配置尚未加载时不写入缓存，
	/// 由 {@link #of} 在配置可用后补上。
	public static void load( @NotNull Level level )
	{
		if( !RCPCommonConfig.isLoaded( ) ) return;
		
		SETTINGS.put( level, RCPCommonConfig.snapshot( ) );
	}
	
	/// 世界卸载后不再保留它的快照。
	public static void forget( @NotNull Level level )
	{
		SETTINGS.remove( level );
	}
	
	/// 配置加载或重载后清空所有世界的快照。
	public static void clear( )
	{
		SETTINGS.clear( );
	}
}
