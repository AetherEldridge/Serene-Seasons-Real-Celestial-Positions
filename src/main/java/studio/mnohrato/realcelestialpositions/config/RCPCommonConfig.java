
package studio.mnohrato.realcelestialpositions.config;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import org.jetbrains.annotations.NotNull;
import studio.mnohrato.realcelestialpositions.SSRealCelestialPositions;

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
		if( event.getConfig().getType() != ModConfig.Type.COMMON ) return;
		// todo
	}
}
