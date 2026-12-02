package com.amensjobs;

import java.io.File;

import net.minecraftforge.common.MinecraftForge;

import org.apache.logging.log4j.Logger;

import com.amensjobs.commands.CommandAmj;
import com.amensjobs.common.CommonProxy;
import com.amensjobs.config.AmensJobsConfig;
import com.amensjobs.entity.EntityLumberjack;
import com.amensjobs.entity.EntityMerchant;
import com.amensjobs.entity.EntityMiner;
import com.amensjobs.events.JobEventHandler;
import com.amensjobs.events.StructureCollisionHandler;
import com.amensjobs.events.WorkWorldEventHandler;
import com.amensjobs.items.ModItems;
import com.amensjobs.network.NetworkHandler;
import com.amensjobs.work.WorkWorldManager;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.Mod.EventHandler;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.registry.EntityRegistry;

@Mod(modid = AmensJobs.MODID, name = AmensJobs.MODNAME, version = Tags.VERSION)
public class AmensJobs {

    public static final String MODID = "amensjobs";
    public static final String MODNAME = "AmensJobs";

    @Mod.Instance(MODID)
    public static AmensJobs instance;

    @SidedProxy(clientSide = "com.amensjobs.client.ClientProxy", serverSide = "com.amensjobs.common.CommonProxy")
    public static CommonProxy proxy;

    public static Logger LOG;
    public static File configDir;

    @EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        LOG = event.getModLog();
        configDir = new File(event.getModConfigurationDirectory(), "AmensJobs");
        if (!configDir.exists()) {
            configDir.mkdirs();
        }
        AmensJobsConfig.init(new File(configDir, "amensjobs.cfg"));
        WorkWorldManager.loadJoinLocation();

        // Предметы
        ModItems.init();

        // NPC
        EntityRegistry.registerModEntity(EntityLumberjack.class, "lumberjack", 0, this, 80, 3, true);
        EntityRegistry.registerModEntity(EntityMiner.class, "miner", 1, this, 80, 3, true);
        EntityRegistry.registerModEntity(EntityMerchant.class, "merchant", 2, this, 80, 3, true);

        proxy.preInit(event);
        LOG.info("[AmensJobs] preInit OK");
    }

    @EventHandler
    public void init(FMLInitializationEvent event) {
        NetworkHandler.init();

        // Регистрация событий
        JobEventHandler handler = new JobEventHandler();
        StructureCollisionHandler collisionHandler = new StructureCollisionHandler();
        WorkWorldEventHandler workHandler = new WorkWorldEventHandler();

        MinecraftForge.EVENT_BUS.register(collisionHandler);
        FMLCommonHandler.instance()
            .bus()
            .register(collisionHandler);

        MinecraftForge.EVENT_BUS.register(handler);
        FMLCommonHandler.instance()
            .bus()
            .register(handler);

        MinecraftForge.EVENT_BUS.register(workHandler);
        FMLCommonHandler.instance()
            .bus()
            .register(workHandler);

        proxy.init(event);
        LOG.info("[AmensJobs] init OK");
    }

    @EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        proxy.postInit(event);
    }

    @EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new CommandAmj());
        LOG.info("[AmensJobs] Server started. Debug command /amj registered.");
    }
}
