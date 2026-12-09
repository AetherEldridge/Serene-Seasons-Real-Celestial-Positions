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

import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import studio.mnohrato.realcelestialpositions.client.ClientSkyTimeMapper;

/// ### 让天空颜色、亮度、星光和云跟随真实太阳高度角
///
/// 原版这四个方法都只从 `getTimeOfDay` 取一个“时间角”，再用 `cos(2π · t)` 当作
/// 太阳高度。只要把这次取值的返回值换成由 {@link ClientSkyTimeMapper} 计算出的、与真实
/// 高度角对应的值，天空就会呈现“原版中同一太阳高度角”的样子：
///
/// - 极夜时即使游戏刻在正午，`getSkyColor` / `getSkyDarken` 也会像原版深夜一样暗，
///   `LightTexture`（世界光照贴图）同样变暗；
/// - 极昼时即使游戏刻在午夜，天空和世界也保持明亮，星星不会出现。
@Mixin(
	value = ClientLevel.class
)
public class ClientLevelMixin
{
	/// 四个方法各调用一次 `getTimeOfDay`，返回值统一交给 {@link ClientSkyTimeMapper}
	@Redirect(
		method = { "getSkyDarken", "getSkyColor", "getCloudColor", "getStarBrightness" },
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/multiplayer/ClientLevel;getTimeOfDay(F)F"
		)
	)
	private float realcelestialpositions$mapTimeOfDay( ClientLevel level, float partialTick )
	{
		return ClientSkyTimeMapper.mapTimeOfDay( level );
	}
}
