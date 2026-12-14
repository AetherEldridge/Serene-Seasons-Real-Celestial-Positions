/* ____    __   ______________
  / __/___/ /  /  _/_  __/ __/
 / _//___/ /___/ /  / / / _/
/___/   /____/___/ /_/ /___/

E-LITE shaders 5 - rcp_celestial.glsl
Optional bridge to the Real Celestial Positions (RCP) mod.

While a world is handled by RCP, these uniforms describe the real celestial
sphere. Coordinates are Minecraft world space: +X east, +Y zenith, +Z south.

If RCP is not installed, or the current dimension / configuration is not
handled by it, rcpEnabled == 0 and every other value is only a harmless
fallback. Every user of this file must check rcpIsActive() first, so a pack
that ships this file still behaves exactly like before on other setups.
*/

#ifndef RCP_CELESTIAL_GLSL
#define RCP_CELESTIAL_GLSL

uniform float rcpEnabled;        // 1 = real astronomy is driving the sky, 0 = vanilla path
uniform vec3  rcpSunDir;         // world-space unit vector pointing at the real sun
uniform vec3  rcpMoonDir;        // world-space unit vector pointing at the real moon
uniform vec3  rcpCelestialPole;  // world-space unit vector pointing at the north celestial pole
uniform mat4  rcpSkyRotation;    // world space -> fixed star-map space (inverse sky rotation)
uniform float rcpSunAltitude;    // real sun elevation in radians, positive above the horizon
uniform float rcpSunAzimuth;     // real sun azimuth in radians, 0 = north, PI/2 = east

bool rcpIsActive() {
    return rcpEnabled > 0.5;
}

// Rotate a world-space direction into the fixed star-map frame. Stars sampled
// with this direction do not drift with the camera or with the sun's daily
// path: they stay fixed on the celestial sphere, so during the day the whole
// field turns around the real celestial pole (rcpCelestialPole).
vec3 rcpToCelestial(vec3 worldDirection) {
    return mat3(rcpSkyRotation) * worldDirection;
}

// +1 when the real sun is above the horizon, -1 otherwise. Unlike worldTime or
// sunAngle this is also correct during polar day / polar night, where the game
// clock still says "noon" while the sun never rises.
float rcpDaySide() {
    return rcpSunAltitude >= 0.0 ? 1.0 : -1.0;
}

// Day/night blend that follows the real sun instead of the game clock.
// `fallback` is the pack's original clock-based light_mix (see
// shaders.properties), used verbatim whenever RCP is not driving the sky.
// The +/-0.125 rad band roughly matches the ~600 tick transition E-LITE uses
// around sunrise and sunset.
float rcpLightMix(float fallback) {
    if (!rcpIsActive()) return fallback;
    return clamp(rcpSunAltitude * 4.0 + 0.5, 0.0, 1.0);
}

#endif
