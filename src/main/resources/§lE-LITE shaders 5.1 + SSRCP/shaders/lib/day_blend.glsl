/* MakeUp - E-LITE shaders 5 - day_blend.glsl
Day blend functions.

Javier Garduño - GNU Lesser General Public License v3.0
*/

#include "/lib/rcp_celestial.glsl"

float absSunRotation = abs(sunPathRotation); // Absolute value of Sun path rotation.

// --- Real Celestial Positions (optional) ---
// E-LITE normally derives its whole day/night palette from day_moment,
// day_mixer and night_mixer, which shaders.properties computes from worldTime.
// That clock keeps running during polar day / polar night, and it also ignores
// the real solar declination, so while the RCP mod drives the sky these three
// quantities are derived from the real solar elevation instead.
float rcpBlendDayMixer() {
    if (!rcpIsActive()) return day_mixer;
    // 0 at the horizon, 1 once the sun is roughly 14 degrees above it.
    return smoothstep(0.0, 0.25, rcpSunDir.y);
}

float rcpBlendNightMixer() {
    if (!rcpIsActive()) return night_mixer;
    // 0 at the horizon, 1 once the sun is roughly 12 degrees below it.
    return 1.0 - smoothstep(-0.20, 0.0, rcpSunDir.y);
}

float rcpBlendNightFactor() {
    if (!rcpIsActive()) return smoothstep(0.45, 0.52 + (absSunRotation / 900.0), day_moment);
    // The real horizon decides instead of the hour angle. The band is wide
    // enough to keep E-LITE's long sunset / sunrise palette.
    return 1.0 - smoothstep(-0.15, 0.10, rcpSunDir.y);
}

vec3 dayBlgcy(vec3 sunset, vec3 day, vec3 night) {
    // f(x) = min(-((x-.25)^2)∙20 + 1.25, 1)
    // g(x) = min(-((x-.75)^2)∙50 + 3.125, 1)

    vec3 day_color = mix(sunset, day, rcpBlendDayMixer());
    vec3 night_color = mix(sunset, night, rcpBlendNightMixer());

    return mix(day_color, night_color, rcpBlendNightFactor());
}

float dayBFlgcy(float sunset, float day, float night) {
    // f(x) = min(-((x-.25)^2)∙20 + 1.25, 1)
    // g(x) = min(-((x-.75)^2)∙50 + 3.125, 1)

    float day_value = mix(sunset, day, rcpBlendDayMixer());
    float night_value = mix(sunset, night, rcpBlendNightMixer() + 0.1);

    return mix(day_value, night_value, rcpBlendNightFactor());
}

#if COLOR_SCHEME == 2
    vec3 dayBlend(vec3 sunset, vec3 day, vec3 night) {
        // f(x) = min(-((x-.25)^2)∙20 + 1.25, 1)
        // g(x) = min(-((x-.75)^2)∙50 + 3.125, 1)

        vec3 day_color = mix(sunset, day, rcpBlendDayMixer());
        vec3 night_color = mix(sunset, night, clamp(rcpBlendNightMixer() - dayBFlgcy(1.0, 0.0, 0.1), 0.0, 1.0));

        return mix(day_color, night_color, rcpBlendNightFactor());
    }

    float dayBF(float sunset, float day, float night) {
        // f(x) = min(-((x-.25)^2)∙20 + 1.25, 1)
        // g(x) = min(-((x-.75)^2)∙50 + 3.125, 1)

        float day_value = mix(sunset, day, rcpBlendDayMixer());
        float night_value = mix(day_value, night, clamp(rcpBlendNightMixer() - dayBFlgcy(1.0, 0.0, 0.1), 0.0, 1.0));

        return mix(day_value, night_value, rcpBlendNightFactor());
    }
#else
    vec3 dayBlend(vec3 sunset, vec3 day, vec3 night) {
        // f(x) = min(-((x-.25)^2)∙20 + 1.25, 1)
        // g(x) = min(-((x-.75)^2)∙50 + 3.125, 1)

        vec3 day_color = mix(sunset, day, rcpBlendDayMixer());
        vec3 night_color = mix(sunset, night, rcpBlendNightMixer());

        return mix(day_color, night_color, rcpBlendNightFactor());
    }

    float dayBF(float sunset, float day, float night) {
        // f(x) = min(-((x-.25)^2)∙20 + 1.25, 1)
        // g(x) = min(-((x-.75)^2)∙50 + 3.125, 1)

        float day_value = mix(sunset, day, rcpBlendDayMixer());
        float night_value = mix(sunset, night, rcpBlendNightMixer());

        return mix(day_value, night_value, rcpBlendNightFactor());
    }
#endif

vec3 dayBlendVoxy(vec3 sunset, vec3 day, vec3 night, float dayMixerV, float nightMixerV, float dayMomentV) {
    // f(x) = min(-((x-.25)^2)∙20 + 1.25, 1)
    // g(x) = min(-((x-.75)^2)∙50 + 3.125, 1)

    vec3 dayColor = mix(sunset, day, dayMixerV);
    vec3 nightColor = mix(sunset, night, nightMixerV);

    return mix(dayColor, nightColor, smoothstep(0.45, 0.52 + (absSunRotation / 900), dayMomentV));
}

float dayBlendFloatVoxy(float sunset, float day, float night, float dayMixerV, float nightMixerV, float dayMomentV) {
    // f(x) = min(-((x-.25)^2)∙20 + 1.25, 1)
    // g(x) = min(-((x-.75)^2)∙50 + 3.125, 1)

    float dayValue = mix(sunset, day, dayMixerV);
    float nightValue = mix(sunset, night, nightMixerV);

    return mix(dayValue, nightValue, smoothstep(0.45, 0.52 + (absSunRotation / 600), dayMomentV));
}

#if COLOR_SCHEME == 2
    vec3 dayBlendVoxyN(vec3 sunset, vec3 day, vec3 night, float dayMixerV, float nightMixerV, float dayMomentV) {
        // f(x) = min(-((x-.25)^2)∙20 + 1.25, 1)
        // g(x) = min(-((x-.75)^2)∙50 + 3.125, 1)

        vec3 dayColor = mix(sunset, day, dayMixerV);
        vec3 nightColor = mix(sunset, night, clamp(nightMixerV - dayBlendFloatVoxy(0.975, 0.0, 0.0, dayMixerV, nightMixerV, dayMomentV), 0.0, 1.0));

        return mix(dayColor, nightColor, smoothstep(0.45, 0.52 + (absSunRotation / 900.0), dayMomentV));
    }

    float dayBlendFloatVoxyN(float sunset, float day, float night, float dayMixerV, float nightMixerV, float dayMomentV) {
        // f(x) = min(-((x-.25)^2)∙20 + 1.25, 1)
        // g(x) = min(-((x-.75)^2)∙50 + 3.125, 1)

        float dayValue = mix(sunset, day, dayMixerV);
        float nightValue = mix(dayValue, night, clamp(nightMixerV - dayBlendFloatVoxy(0.975, 0.0, 0.0, dayMixerV, nightMixerV, dayMomentV), 0.0, 1.0));

        return mix(dayValue, nightValue, smoothstep(0.45, 0.52 + (absSunRotation / 900.0), dayMomentV));
    }
#else
    vec3 dayBlendVoxyN(vec3 sunset, vec3 day, vec3 night, float dayMixerV, float nightMixerV, float dayMomentV) {
        // f(x) = min(-((x-.25)^2)∙20 + 1.25, 1)
        // g(x) = min(-((x-.75)^2)∙50 + 3.125, 1)

        vec3 dayColor = mix(sunset, day, dayMixerV);
        vec3 nightColor = mix(sunset, night, nightMixerV);

        return mix(dayColor, nightColor, smoothstep(0.45, 0.52 + (absSunRotation / 900.0), dayMomentV));
    }

    float dayBlendFloatVoxyN(float sunset, float day, float night, float dayMixerV, float nightMixerV, float dayMomentV) {
        // f(x) = min(-((x-.25)^2)∙20 + 1.25, 1)
        // g(x) = min(-((x-.75)^2)∙50 + 3.125, 1)

        float dayValue = mix(sunset, day, dayMixerV);
        float nightValue = mix(dayValue, night, nightMixerV);

        return mix(dayValue, nightValue, smoothstep(0.45, 0.52 + (absSunRotation / 900.0), dayMomentV));
    }
#endif