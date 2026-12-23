# Media3, Room, Compose and Glasmio publish their own consumer rules.
# Glasmio's glass renderer keeps its own JNI field holder via its consumer rule.
-keep class io.github.neoruaa.glasmio.glass.LiquidMenuNativeField { *; }
-dontwarn org.jetbrains.annotations.**
# Keep shrinking and obfuscation, but skip whole-program optimization to keep R8 within
# the memory budget of the build machine.
-dontoptimize
