package com.amensjobs.client;

import net.minecraft.client.Minecraft;
import net.minecraftforge.common.MinecraftForge;

import com.amensjobs.client.render.RenderLumberjack;
import com.amensjobs.client.render.RenderMerchant;
import com.amensjobs.client.render.RenderMiner;
import com.amensjobs.common.CommonProxy;
import com.amensjobs.entity.EntityLumberjack;
import com.amensjobs.entity.EntityMerchant;
import com.amensjobs.entity.EntityMiner;

import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.event.FMLInitializationEvent;

public class ClientProxy extends CommonProxy {

    @Override
    public void init(FMLInitializationEvent event) {
        super.init(event);

        RenderingRegistry.registerEntityRenderingHandler(EntityLumberjack.class, new RenderLumberjack());
        RenderingRegistry.registerEntityRenderingHandler(EntityMiner.class, new RenderMiner());
        RenderingRegistry.registerEntityRenderingHandler(EntityMerchant.class, new RenderMerchant());

        MinecraftForge.EVENT_BUS.register(new GuiJobOverlay());
        MinecraftForge.EVENT_BUS.register(new TargetBlockRenderer());
        MinecraftForge.EVENT_BUS.register(new ClientBlockInteractionHandler());
        MinecraftForge.EVENT_BUS.register(new WorkWorldClientHandler());

        ClientMouseHandler mouseHandler = new ClientMouseHandler();
        MinecraftForge.EVENT_BUS.register(mouseHandler);
        FMLCommonHandler.instance()
            .bus()
            .register(mouseHandler);
    }

    @Override
    public void openNpcDialog(final int jobType) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.func_152344_a(new Runnable() {

            @Override
            public void run() {
                mc.displayGuiScreen(new GuiNpcDialog(jobType));
            }
        });
    }

    @Override
    public void openShop() {
        Minecraft mc = Minecraft.getMinecraft();
        mc.func_152344_a(new Runnable() {

            @Override
            public void run() {
                mc.displayGuiScreen(new GuiShop());
            }
        });
    }
}
