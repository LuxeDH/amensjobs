package com.amensjobs.work;

import net.minecraft.entity.Entity;
import net.minecraft.world.Teleporter;
import net.minecraft.world.WorldServer;

public class WorkTeleporter extends Teleporter {

    public WorkTeleporter(WorldServer world) {
        super(world);
    }

    @Override
    public void placeInPortal(Entity entity, double x, double y, double z, float rotation) {
        entity.setLocationAndAngles(x, y, z, rotation, entity.rotationPitch);
        entity.motionX = 0;
        entity.motionY = 0;
        entity.motionZ = 0;
    }

    @Override
    public boolean placeInExistingPortal(Entity entity, double x, double y, double z, float rotation) {
        return false;
    }

    @Override
    public boolean makePortal(Entity entity) {
        return true;
    }

    @Override
    public void removeStalePortalLocations(long worldTime) {
        // Ничего
    }
}
