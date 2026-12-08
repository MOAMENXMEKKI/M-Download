# yt-dlp talks to its Python runtime through reflection-free JNI, but keep the wrapper
# classes so release builds with minification later stay safe.
-keep class com.yausername.** { *; }
-keep class com.yausername.youtubedl_android.mapper.** { *; }
