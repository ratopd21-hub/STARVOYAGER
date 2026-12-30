# STARVOYAGER

STARVOYAGER is an Android first-person space exploration prototype.

## Current build
- Native Android application using Kotlin and OpenGL ES 2.0.
- Landscape orientation and touch controls.
- First-person camera with a virtual joystick and swipe look control.
- Spherical Earth starting scene with a small procedural landing-site grove.
- Flight mode for leaving the surface and exploring the compressed planetary preview.
- Planet reference data stored in SI units, including radii, masses, orbital elements, rotation periods, atmosphere and weather notes.
- Kepler equation solver for approximate heliocentric orbital positions.

## Controls
- Left virtual joystick: move.
- Swipe on the right side: look around.
- Flight button: toggle surface/flight movement.

## Important simulation note
The planetary reference data uses SI units. The current OpenGL scene is a visual prototype and uses compressed display distances so planets can be seen on a phone. It is not yet a full N-body simulation, terrain dataset, or scientifically accurate real-time sky renderer. Earth surface shading and the grove are procedural placeholders, not satellite imagery or a real-world map.

## Build
GitHub Actions builds a debug APK on every push to main and uploads it as the STARVOYAGER-debug-apk artifact. Open the Actions tab, select the latest successful run, and download its artifact.
