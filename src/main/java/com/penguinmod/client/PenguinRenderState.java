package com.penguinmod.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** Render state for the penguin. */
public class PenguinRenderState extends LivingEntityRenderState {
    /** Tamed penguins use the tamed model and texture. */
    public boolean tamed;
    /** True while the penguin carries a cod in its beak (just before it eats it). */
    public boolean holdingCod;
    /** Belly-sliding on ice. */
    public boolean sliding;
    /** Swimming (deep enough in water): body lies flat and paddles. */
    public boolean swimming;
}
