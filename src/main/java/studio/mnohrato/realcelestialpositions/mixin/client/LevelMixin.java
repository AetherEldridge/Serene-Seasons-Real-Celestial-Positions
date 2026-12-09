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

import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import studio.mnohrato.realcelestialpositions.client.SkyTimeMapper;

/// ### `Level` 中另外两处由 `getTimeOfDay` 派生的天空状态
///
/// 除了 {@link ClientLevelMixin} 里的四个天空颜色方法，原版还有两条路径会绕开它们
/// 直接读取 `getTimeOfDay`：
///
/// - `Level#getSunAngle`：返回 `2π · t`，被 `LevelRenderer#renderSky` 和
///   `FogRenderer#setupColor` 用来决定日出/日落光晕朝向哪一侧；
/// - `Level#updateSkyBrightness`：把 `cos(2π · t)` 量化成 `skyDarken`，供
///   `getMaxLocalRawBrightness` 等光照查询使用。
///
/// 这两个方法都定义在 `Level` 里，有方法体，可以正常注入；而 `getTimeOfDay` 是
/// `LevelTimeAccess` 的接口默认方法，Mixin 0.8.5 无法对接口方法注入，所以只能
/// 从调用点替换返回值。
///
/// 单人游戏的内置服务端也使用 `Level`，因此 `SkyTimeMapper` 内部会先判断
/// `this` 是否为 `ClientLevel`：服务端（以及专用服务器，如果该 mixin 被加载）
/// 始终得到未修改的原版值。
@Mixin(
	value = Level.class
)
public class LevelMixin
{
	@Redirect(
		method = "getSunAngle",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/level/Level;getTimeOfDay(F)F"
		)
	)
	private float realcelestialpositions$mapSunAngle( Level level, float partialTick )
	{
		return SkyTimeMapper.mapTimeOfDay( level );
	}
	
	@Redirect(
		method = "updateSkyBrightness",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/level/Level;getTimeOfDay(F)F"
		)
	)
	private float realcelestialpositions$mapSkyDarken( Level level, float partialTick )
	{
		return SkyTimeMapper.mapTimeOfDay( level );
	}
}
