# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile
# Firebase Realtime Database uses JavaBean accessors reflectively when mapping data snapshots.
# Keep only the persisted model accessors instead of every member in the models package.
-keepclassmembers class com.panosdim.flatman.models.Flat {
    public <init>();
    public *** get*();
    public void set*(***);
}
-keepclassmembers class com.panosdim.flatman.models.Lessee {
    public <init>();
    public *** get*();
    public void set*(***);
}
-keepclassmembers class com.panosdim.flatman.models.Transaction {
    public <init>();
    public *** get*();
    public void set*(***);
}
-keepattributes Signature,*Annotation*,InnerClasses,EnclosingMethod

# snapshot.getValue<T>() (KTX) creates anonymous GenericTypeIndicator subclasses whose generic
# superclass signature is read reflectively. R8 full mode strips Signature from non-kept classes
# and may merge/reshape the hierarchy, causing "Not a direct subclass of GenericTypeIndicator".
-keep class com.google.firebase.database.GenericTypeIndicator { *; }
-keep,allowobfuscation class * extends com.google.firebase.database.GenericTypeIndicator