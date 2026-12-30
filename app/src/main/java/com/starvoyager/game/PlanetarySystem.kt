package com.starvoyager.game

import kotlin.math.*

/**
 * Physical reference data and Keplerian orbit solver.
 * SI units are retained here. Rendering must use a separate camera-relative
 * representation; never feed AU-scale coordinates directly to OpenGL floats.
 */
object PlanetarySystem {
    const val G = 6.67430e-11
    const val AU = 149_597_870_700.0
    const val SOLAR_MASS = 1.98847e30
    const val EARTH_RADIUS = 6_371_000.0
    const val EARTH_MASS = 5.9722e24
    const val EARTH_ROTATION_SECONDS = 86_164.0905
    const val EARTH_ORBIT_SECONDS = 365.256363004 * 86_400.0

    data class Body(
        val name: String,
        val radiusM: Double,
        val massKg: Double,
        val semiMajorAxisM: Double,
        val eccentricity: Double,
        val inclinationDeg: Double,
        val orbitalPeriodDays: Double,
        val rotationPeriodHours: Double,
        val axialTiltDeg: Double,
        val atmosphere: String,
        val weather: String,
        val hasSolidSurface: Boolean
    ) {
        /** Heliocentric position in metres, in a simplified fixed orbital plane. */
        fun positionAtDays(daysSinceEpoch: Double): DoubleArray {
            if (semiMajorAxisM == 0.0) return doubleArrayOf(0.0, 0.0, 0.0)
            val meanMotion = 2.0 * Math.PI / orbitalPeriodDays
            val meanAnomaly = (meanMotion * daysSinceEpoch) % (2.0 * Math.PI)
            var eccentricAnomaly = meanAnomaly
            repeat(12) {
                eccentricAnomaly -= (eccentricAnomaly - eccentricity * sin(eccentricAnomaly) - meanAnomaly) /
                    (1.0 - eccentricity * cos(eccentricAnomaly))
            }
            val xOrbital = semiMajorAxisM * (cos(eccentricAnomaly) - eccentricity)
            val zOrbital = semiMajorAxisM * sqrt(1.0 - eccentricity * eccentricity) * sin(eccentricAnomaly)
            val inc = Math.toRadians(inclinationDeg)
            return doubleArrayOf(xOrbital, zOrbital * sin(inc), zOrbital * cos(inc))
        }
    }

    val bodies = listOf(
        Body("Mercury", 2_439_700.0, 3.3011e23, 57_909_050_000.0, .2056, 7.005, 87.969, 1407.6, .034,
            "Almost none", "No ordinary weather; extreme temperature changes", true),
        Body("Venus", 6_051_800.0, 4.8675e24, 108_208_000_000.0, .0068, 3.3947, 224.701, -5832.5, 177.36,
            "Very dense CO2", "Sulfuric-acid clouds; extreme heat; super-rotation", true),
        Body("Earth", EARTH_RADIUS, EARTH_MASS, AU, .0167, 0.0, 365.256, 23.934, 23.44,
            "Nitrogen-oxygen", "Clouds, rain, snow, storms and regional climates", true),
        Body("Mars", 3_389_500.0, 6.4171e23, 227_939_200_000.0, .0934, 1.850, 686.980, 24.623, 25.19,
            "Thin CO2", "Dust devils and regional/global dust storms", true),
        Body("Jupiter", 69_911_000.0, 1.8982e27, 778_570_000_000.0, .0489, 1.303, 4332.59, 9.925, 3.13,
            "Hydrogen and helium", "Powerful jet streams and long-lived giant vortices", false),
        Body("Saturn", 58_232_000.0, 5.6834e26, 1_433_529_000_000.0, .0565, 2.485, 10759.22, 10.7, 26.73,
            "Hydrogen and helium", "Fast winds and large atmospheric storms", false),
        Body("Uranus", 25_362_000.0, 8.6810e25, 2_872_463_000_000.0, .0457, .773, 30688.5, -17.24, 97.77,
            "Hydrogen, helium and methane", "Cold atmosphere with seasonal weather", false),
        Body("Neptune", 24_622_000.0, 1.02413e26, 4_495_060_000_000.0, .0113, 1.770, 60182.0, 16.11, 28.32,
            "Hydrogen, helium and methane", "Very fast winds and dark atmospheric vortices", false)
    )

    fun surfaceGravity(body: Body): Double = G * body.massKg / (body.radiusM * body.radiusM)

    /** Newtonian point-mass acceleration in metres per second squared. */
    fun gravitationalAcceleration(bodyMassKg: Double, dxM: Double, dyM: Double, dzM: Double): DoubleArray {
        val r2 = dxM * dxM + dyM * dyM + dzM * dzM
        if (r2 < 1e-12) return doubleArrayOf(0.0, 0.0, 0.0)
        val factor = -G * bodyMassKg / (r2 * sqrt(r2))
        return doubleArrayOf(dxM * factor, dyM * factor, dzM * factor)
    }
}
