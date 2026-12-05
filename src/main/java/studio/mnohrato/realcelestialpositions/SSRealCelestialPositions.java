package studio.mnohrato.realcelestialpositions;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.jetbrains.annotations.Contract;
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
		ctx.registerConfig( ModConfig.Type.COMMON, RCPCommonConfig.spec( ) , "%s/common.toml".formatted( MOD_ID ) );
		ctx.registerConfig( ModConfig.Type.CLIENT, RCPClientConfig.spec( ) , "%s/client.toml".formatted( MOD_ID ) );
	}
	
	@NotNull
	public static ResourceLocation location( String name )
	{
		return ResourceLocation.fromNamespaceAndPath( MOD_ID, name );
	}
}
