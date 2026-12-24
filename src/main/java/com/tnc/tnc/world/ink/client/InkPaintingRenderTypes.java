package com.tnc.tnc.world.ink.client;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import com.mojang.blaze3d.vertex.*;

/** The active renderer owns shader, output target, texture and blend state. */
final class InkPaintingRenderTypes extends RenderType {
    private InkPaintingRenderTypes(){super("tnc_wash",DefaultVertexFormat.NEW_ENTITY,VertexFormat.Mode.QUADS,256,false,false,()->{},()->{});}
    private static RenderType wash(String name,String texture){
        return create(name,DefaultVertexFormat.NEW_ENTITY,VertexFormat.Mode.QUADS,262144,false,false,
                CompositeState.builder().setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_SHADER)
                .setTextureState(new TextureStateShard(ResourceLocation.fromNamespaceAndPath("tnc",texture),true,false))
                .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setLightmapState(LIGHTMAP).setOverlayState(OVERLAY)
                .setCullState(NO_CULL).setDepthTestState(LEQUAL_DEPTH_TEST).setWriteMaskState(COLOR_WRITE)
                .setOutputState(MAIN_TARGET).createCompositeState(false));
    }
    private static final RenderType PAINT=wash("tnc_paper_landscape","dynamic/ink_shanshui_neutral");
    static final RenderType INK=wash("tnc_paper_ink","textures/entity/ink_crane_primitive.png");
    static final RenderType DRAGON_LIGHT=wash("tnc_panlong_light","textures/particle/mana_glow.png");
    static final RenderType DRY=wash("tnc_paper_dry","textures/entity/ink_brush_strip.png");
    static RenderType paint(){return PAINT;}
}
