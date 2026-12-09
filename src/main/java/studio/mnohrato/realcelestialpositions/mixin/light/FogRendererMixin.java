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

package studio.mnohrato.realcelestialpositions.mixin.light;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import studio.mnohrato.realcelestialpositions.client.SkyTimeMapper;

/// ### 雾色也跟随真实太阳高度角
///
/// `FogRenderer#setupColor` 会两次读取 `getTimeOfDay`：
///
/// 1. 计算 `cos(2π · t) · 2 + 0.5`，作为“天有多亮”的系数去缩放生物群系雾色；
/// 2. 作为参数传给 `getSunriseColor`，决定日出/日落颜色的强度。
///
/// 如果只改 `ClientLevel#getSkyColor`，天空是亮的而远处地形的雾仍然是夜间的暗色，
/// 极昼/极夜时会非常明显。`setupColor` 是静态方法，因此处理器也必须是静态的；
/// 两次调用都在同一个方法里，一次 `@Redirect` 就能覆盖。
@Mixin(
	value = FogRenderer.class
)
public class FogRendererMixin
{
	@Redirect(
		method = "setupColor",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/multiplayer/ClientLevel;getTimeOfDay(F)F"
		)
	)
	private static float realcelestialpositions$mapFogTimeOfDay( ClientLevel level, float partialTick )
	{
		return SkyTimeMapper.mapTimeOfDay( level );
	}
}
