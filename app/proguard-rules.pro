# Default ProGuard rules. Minification is disabled for release in this project,
# so these are only a safety net if it is later enabled.

# Gson model classes are populated reflectively.
-keep class com.example.travelcompanion.data.** { *; }
