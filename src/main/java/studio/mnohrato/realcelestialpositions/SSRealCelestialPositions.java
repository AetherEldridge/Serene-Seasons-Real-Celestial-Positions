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

package studio.mnohrato.realcelestialpositions;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import studio.mnohrato.realcelestialpositions.config.RCPClientConfig;
import studio.mnohrato.realcelestialpositions.config.RCPCommonConfig;

@Mod(
	value = SSRealCelestialPositions.MOD_ID
)
public class SSRealCelestialPositions
{
	public static final String MOD_ID = "realcelestialpositions";
	public static final Logger LOGGER = LogUtils.getLogger( );
	
	public SSRealCelestialPositions( @NotNull FMLJavaModLoadingContext ctx )
	{
		ctx.registerConfig( ModConfig.Type.COMMON, RCPCommonConfig.spec( ), "%s/common.toml".formatted( MOD_ID ) );
		
		if( !isClient() ) return;
		ctx.registerConfig( ModConfig.Type.CLIENT, RCPClientConfig.spec( ), "%s/client.toml".formatted( MOD_ID ) );
	}
	
	public static boolean isClient()
	{
		return FMLEnvironment.dist.isClient( );
	}
	
	@NotNull
	public static ResourceLocation location( String name )
	{
		return ResourceLocation.fromNamespaceAndPath( MOD_ID, name );
	}
}
