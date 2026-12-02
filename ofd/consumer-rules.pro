# Flyme asks contexts for mzNightModeUseOf() by name; keep the override in shrunk apps
-keepclassmembers class * extends android.content.Context {
    public int mzNightModeUseOf();
}
