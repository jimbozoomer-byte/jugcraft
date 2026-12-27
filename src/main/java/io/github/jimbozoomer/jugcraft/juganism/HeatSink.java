package io.github.jimbozoomer.jugcraft.juganism;

/** Temperature in kelvins. Only an active heat consumer accepts a heater pulse. */
interface HeatSink {
    boolean needsHeat();
    double temperature();
    double addHeat(double offered);
}
