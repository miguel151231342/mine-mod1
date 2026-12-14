package br.knocker.client;

import br.knocker.Knocker;
import br.knocker.KnockerMod;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

@Mod.EventBusSubscriber(modid = KnockerMod.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class Client {
    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(KnockerMod.KNOCKER.get(), Renderer::new);
    }

    static class Model extends DefaultedEntityGeoModel<Knocker> {
        Model() { super(new ResourceLocation(KnockerMod.ID, "knocker"), true); }

        @Override
        public ResourceLocation getTextureResource(Knocker k) {
            return new ResourceLocation(KnockerMod.ID,
                    k.isAggressive() ? "textures/entity/knocker_angry.png" : "textures/entity/knocker.png");
        }
    }

    static class Renderer extends GeoEntityRenderer<Knocker> {
        Renderer(EntityRendererProvider.Context ctx) {
            super(ctx, new Model());
            withScale(0.9375f);
        }
    }
}
