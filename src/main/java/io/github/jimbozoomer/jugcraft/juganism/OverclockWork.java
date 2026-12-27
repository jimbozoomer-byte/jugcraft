package io.github.jimbozoomer.jugcraft.juganism;

import net.minecraft.server.level.ServerLevel;

/** A production pass excludes world ticks, cable I/O, chunk tickets and unrelated block callbacks. */
interface OverclockWork {
    int accelerate(ServerLevel world, int limit);
}
