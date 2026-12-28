package dev.doolemc.craftbook.neoforge.gametest;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** Data on an item that leads back to itself, so writing it never ends. Mods have such, for example a pool of structures. */
enum Endless {
    VALUE;

    static final Codec<Endless> CODEC = Codec.recursive("endless", self -> RecordCodecBuilder.create(instance ->
            instance.group(self.fieldOf("next").forGetter(value -> value)).apply(instance, next -> VALUE)));
}
