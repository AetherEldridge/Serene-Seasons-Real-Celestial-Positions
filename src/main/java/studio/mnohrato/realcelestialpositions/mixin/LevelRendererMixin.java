package studio.mnohrato.realcelestialpositions.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LevelRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
	value = LevelRenderer.class
)
public class LevelRendererMixin
{
	@Inject(
		method = "renderSky(Lcom/mojang/blaze3d/vertex/PoseStack;Lorg/joml/Matrix4f;FLnet/minecraft/client/Camera;ZLjava/lang/Runnable;)V",
		at = @At(
			value = "HEAD"
		),
		cancellable = true
	)
	private void onRenderSky( PoseStack pose, Matrix4f m4f, float tick, Camera cam, boolean isFoggy, Runnable runnable, CallbackInfo ci )
	{
		// todo
		
		//		if( level.effects( ).renderSky( level, ticks, p_202426_, p_202424_, p_202427_, p_254034_, p_202428_, p_202429_ ) )
		//			return;
		//		p_202429_.run( );
		//		if( !p_202428_ )
		//		{
		//			FogType fogtype = p_202427_.getFluidInCamera( );
		//			if( fogtype != FogType.POWDER_SNOW && fogtype != FogType.LAVA && !this.doesMobEffectBlockSky( p_202427_ ) )
		//			{
		//				if( this.minecraft.level.effects( ).skyType( ) == DimensionSpecialEffects.SkyType.END )
		//				{
		//					this.renderEndSky( p_202424_ );
		//				}
		//				else if( this.minecraft.level.effects( ).skyType( ) == DimensionSpecialEffects.SkyType.NORMAL )
		//				{
		//					Vec3 vec3 = this.level.getSkyColor( this.minecraft.gameRenderer.getMainCamera( ).getPosition( ), p_202426_ );
		//					float f = ( float )vec3.x;
		//					float f1 = ( float )vec3.y;
		//					float f2 = ( float )vec3.z;
		//					FogRenderer.levelFogColor( );
		//					BufferBuilder bufferbuilder = Tesselator.getInstance( ).getBuilder( );
		//					RenderSystem.depthMask( false );
		//					RenderSystem.setShaderColor( f, f1, f2, 1.0F );
		//					ShaderInstance shaderinstance = RenderSystem.getShader( );
		//					this.skyBuffer.bind( );
		//					this.skyBuffer.drawWithShader( p_202424_.last( ).pose( ), p_254034_, shaderinstance );
		//					VertexBuffer.unbind( );
		//					RenderSystem.enableBlend( );
		//					float[] afloat = this.level.effects( ).getSunriseColor( this.level.getTimeOfDay( p_202426_ ), p_202426_ );
		//					if( afloat != null )
		//					{
		//						RenderSystem.setShader( GameRenderer::getPositionColorShader );
		//						RenderSystem.setShaderColor( 1.0F, 1.0F, 1.0F, 1.0F );
		//						p_202424_.pushPose( );
		//						p_202424_.mulPose( Axis.XP.rotationDegrees( 90.0F ) );
		//						float f3 = Mth.sin( this.level.getSunAngle( p_202426_ ) ) < 0.0F ? 180.0F : 0.0F;
		//						p_202424_.mulPose( Axis.ZP.rotationDegrees( f3 ) );
		//						p_202424_.mulPose( Axis.ZP.rotationDegrees( 90.0F ) );
		//						float f4 = afloat[ 0 ];
		//						float f5 = afloat[ 1 ];
		//						float f6 = afloat[ 2 ];
		//						Matrix4f matrix4f = p_202424_.last( ).pose( );
		//						bufferbuilder.begin( VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR );
		//						bufferbuilder.vertex( matrix4f, 0.0F, 100.0F, 0.0F ).color( f4, f5, f6, afloat[ 3 ] ).endVertex( );
		//						int i = 16;
		//
		//						for( int j = 0; j <= 16; ++j )
		//						{
		//							float f7 = ( float )j * ( ( float )Math.PI * 2F ) / 16.0F;
		//							float f8 = Mth.sin( f7 );
		//							float f9 = Mth.cos( f7 );
		//							bufferbuilder.vertex( matrix4f, f8 * 120.0F, f9 * 120.0F, -f9 * 40.0F * afloat[ 3 ] ).color( afloat[ 0 ], afloat[ 1 ], afloat[ 2 ], 0.0F ).endVertex( );
		//						}
		//
		//						BufferUploader.drawWithShader( bufferbuilder.end( ) );
		//						p_202424_.popPose( );
		//					}
		//
		//					RenderSystem.blendFuncSeparate(
		//						GlStateManager.SourceFactor.SRC_ALPHA,
		//						GlStateManager.DestFactor.ONE,
		//						GlStateManager.SourceFactor.ONE,
		//						GlStateManager.DestFactor.ZERO
		//					);
		//					p_202424_.pushPose( );
		//					float f11 = 1.0F - this.level.getRainLevel( p_202426_ );
		//					RenderSystem.setShaderColor( 1.0F, 1.0F, 1.0F, f11 );
		//					p_202424_.mulPose( Axis.YP.rotationDegrees( -90.0F ) );
		//					p_202424_.mulPose( Axis.XP.rotationDegrees( this.level.getTimeOfDay( p_202426_ ) * 360.0F ) );
		//					Matrix4f matrix4f1 = p_202424_.last( ).pose( );
		//					float f12 = 30.0F;
		//					RenderSystem.setShader( GameRenderer::getPositionTexShader );
		//					RenderSystem.setShaderTexture( 0, SUN_LOCATION );
		//					bufferbuilder.begin( VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX );
		//					bufferbuilder.vertex( matrix4f1, -f12, 100.0F, -f12 ).uv( 0.0F, 0.0F ).endVertex( );
		//					bufferbuilder.vertex( matrix4f1, f12, 100.0F, -f12 ).uv( 1.0F, 0.0F ).endVertex( );
		//					bufferbuilder.vertex( matrix4f1, f12, 100.0F, f12 ).uv( 1.0F, 1.0F ).endVertex( );
		//					bufferbuilder.vertex( matrix4f1, -f12, 100.0F, f12 ).uv( 0.0F, 1.0F ).endVertex( );
		//					BufferUploader.drawWithShader( bufferbuilder.end( ) );
		//					f12 = 20.0F;
		//					RenderSystem.setShaderTexture( 0, MOON_LOCATION );
		//					int k = this.level.getMoonPhase( );
		//					int l = k % 4;
		//					int i1 = k / 4 % 2;
		//					float f13 = ( float )( l + 0 ) / 4.0F;
		//					float f14 = ( float )( i1 + 0 ) / 2.0F;
		//					float f15 = ( float )( l + 1 ) / 4.0F;
		//					float f16 = ( float )( i1 + 1 ) / 2.0F;
		//					bufferbuilder.begin( VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX );
		//					bufferbuilder.vertex( matrix4f1, -f12, -100.0F, f12 ).uv( f15, f16 ).endVertex( );
		//					bufferbuilder.vertex( matrix4f1, f12, -100.0F, f12 ).uv( f13, f16 ).endVertex( );
		//					bufferbuilder.vertex( matrix4f1, f12, -100.0F, -f12 ).uv( f13, f14 ).endVertex( );
		//					bufferbuilder.vertex( matrix4f1, -f12, -100.0F, -f12 ).uv( f15, f14 ).endVertex( );
		//					BufferUploader.drawWithShader( bufferbuilder.end( ) );
		//					float f10 = this.level.getStarBrightness( p_202426_ ) * f11;
		//					if( f10 > 0.0F )
		//					{
		//						RenderSystem.setShaderColor( f10, f10, f10, f10 );
		//						FogRenderer.setupNoFog( );
		//						this.starBuffer.bind( );
		//						this.starBuffer.drawWithShader( p_202424_.last( ).pose( ), p_254034_, GameRenderer.getPositionShader( ) );
		//						VertexBuffer.unbind( );
		//						p_202429_.run( );
		//					}
		//
		//					RenderSystem.setShaderColor( 1.0F, 1.0F, 1.0F, 1.0F );
		//					RenderSystem.disableBlend( );
		//					RenderSystem.defaultBlendFunc( );
		//					p_202424_.popPose( );
		//					RenderSystem.setShaderColor( 0.0F, 0.0F, 0.0F, 1.0F );
		//					double d0 = this.minecraft.player.getEyePosition( p_202426_ ).y - this.level.getLevelData( ).getHorizonHeight( this.level );
		//					if( d0 < 0.0D )
		//					{
		//						p_202424_.pushPose( );
		//						p_202424_.translate( 0.0F, 12.0F, 0.0F );
		//						this.darkBuffer.bind( );
		//						this.darkBuffer.drawWithShader( p_202424_.last( ).pose( ), p_254034_, shaderinstance );
		//						VertexBuffer.unbind( );
		//						p_202424_.popPose( );
		//					}
		//
		//					RenderSystem.setShaderColor( 1.0F, 1.0F, 1.0F, 1.0F );
		//					RenderSystem.depthMask( true );
		//				}
		//			}
		//		}
	}
}
