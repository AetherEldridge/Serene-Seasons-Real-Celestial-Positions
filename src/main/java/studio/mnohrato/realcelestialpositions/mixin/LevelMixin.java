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

package studio.mnohrato.realcelestialpositions.mixin;

import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import studio.mnohrato.realcelestialpositions.celestial.AstronomySettings;
import studio.mnohrato.realcelestialpositions.celestial.CelestialSettings;
import studio.mnohrato.realcelestialpositions.celestial.SkyTimeMapper;

/// ### 让逻辑亮度跟随真实太阳高度角（双端通用）
///
/// 原版 `Level#updateSkyBrightness` 把 `cos(2π · t)` 量化后写进私有的 `skyDarken`
/// 字段，`getSkyDarken()` 只是返回这个字段。生物生成、光照查询等“逻辑亮度”都走
/// `getSkyDarken()`：
///
/// ```java
/// // LevelReader
/// default int getMaxLocalRawBrightness(BlockPos pos) {
///     return this.getMaxLocalRawBrightness(pos, this.getSkyDarken());
/// }
/// ```
///
/// 而 `Monster#isDarkEnoughToSpawn` 正是用 `getMaxLocalRawBrightness` 判断能否生成。
/// 所以只要让 `getSkyDarken()` 返回由真实太阳高度算出的值，极昼时地表光照就会
/// 始终是 15，敌对生物几乎无法生成；极夜时即使游戏刻是正午也会变暗。
///
/// **不修改 `updateSkyBrightness` 是有意为之。** `isDay()` / `isNight()` 直接读取
/// `skyDarken` 字段，而睡觉判定（`ForgeEventFactory#canPlayerSleep`）依赖 `isDay()`。
/// 保留原版字段，就保留了原版的“什么时候可以睡觉”，即使当地正处于极昼或极夜。
///
/// 这个 mixin 在通用列表里，因此客户端、内置服务端和专用服务端都会生效。
@Mixin(
	value = Level.class
)
public class LevelMixin
{
	@Unique
	private long realcelestialpositions$cacheGameTime = Long.MIN_VALUE;
	@Unique
	private long realcelestialpositions$cacheDayTime = Long.MIN_VALUE;
	@Unique
	private float realcelestialpositions$cacheRain = Float.NaN;
	@Unique
	private float realcelestialpositions$cacheThunder = Float.NaN;
	@Unique
	private AstronomySettings realcelestialpositions$cacheSettings;
	@Unique
	private int realcelestialpositions$cacheSkyDarken;
	
	/// `getSkyDarken()` 会被生物生成等逻辑每个游戏刻调用很多次，因此按
	/// 游戏刻、天气和设置快照缓存结果，避免重复计算三角函数。使用 `gameTime`
	/// 而不是 `dayTime` 作为主键，这样即使关闭了昼夜循环，玩家移动或季节变化
	/// 也仍会在下一个游戏刻更新逻辑亮度。
	@Inject(
		method = "getSkyDarken",
		at = @At(
			value = "HEAD"
		),
		cancellable = true
	)
	private void realcelestialpositions$useAstronomicalSkyDarken( CallbackInfoReturnable< Integer > cir )
	{
		Level level = ( Level )( Object )this;
		
		if( !SkyTimeMapper.isActive( level ) ) return;
		
		AstronomySettings settings = CelestialSettings.of( level );
		long gameTime = level.getGameTime( );
		long dayTime = level.getDayTime( );
		float rain = level.getRainLevel( 1.0F );
		float thunder = level.getThunderLevel( 1.0F );
		
		if( settings != this.realcelestialpositions$cacheSettings
			|| gameTime != this.realcelestialpositions$cacheGameTime
			|| dayTime != this.realcelestialpositions$cacheDayTime
			|| rain != this.realcelestialpositions$cacheRain
			|| thunder != this.realcelestialpositions$cacheThunder )
		{
			int skyDarken = SkyTimeMapper.logicalSkyDarken( level );
			if( skyDarken < 0 ) return;
			
			this.realcelestialpositions$cacheSettings = settings;
			this.realcelestialpositions$cacheGameTime = gameTime;
			this.realcelestialpositions$cacheDayTime = dayTime;
			this.realcelestialpositions$cacheRain = rain;
			this.realcelestialpositions$cacheThunder = thunder;
			this.realcelestialpositions$cacheSkyDarken = skyDarken;
		}
		
		cir.setReturnValue( this.realcelestialpositions$cacheSkyDarken );
	}
}
