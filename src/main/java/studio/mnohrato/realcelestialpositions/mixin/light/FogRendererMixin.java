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

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;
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
	
	/// #### 让雾里的日出/日落色也跟随太阳方位角
	///
	/// 原版用一个只含 X 分量的方向来决定“是否正对着太阳”：
	///
	/// ```java
	/// float f12 = Mth.sin(p_109021_.getSunAngle(p_109020_)) > 0.0F ? -1.0F : 1.0F;
	/// Vector3f vector3f = new Vector3f(f12, 0.0F, 0.0F);
	/// float f16 = p_109019_.getLookVector().dot(vector3f);
	/// ```
	///
	/// 因此雾只会在看向正东或正西时被染成日出/日落色。这里把方向换成真实太阳的
	/// 水平方向，`f16` 就变成“视线与太阳方向的夹角余弦”，雾色高光会跟着太阳走。
	/// `new Vector3f` 在 `setupColor` 里只有这一处，不会误伤其它向量。
	@NotNull
	@Redirect(
		method = "setupColor",
		at = @At(
			value = "NEW",
			target = "org/joml/Vector3f",
			remap = false
		)
	)
	private static Vector3f realcelestialpositions$rotateSunriseFog( float x, float y, float z )
	{
		Minecraft minecraft = Minecraft.getInstance( );
		float azimuth = minecraft == null ? Float.NaN : SkyTimeMapper.sunAzimuth( minecraft.level );
		if( Float.isNaN( azimuth ) ) return new Vector3f( x, y, z );
		
		double radians = Math.toRadians( azimuth );
		return new Vector3f( ( float )-Math.cos( radians ), 0.0F, ( float )-Math.sin( radians ) );
	}
}
