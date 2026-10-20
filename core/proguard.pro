# Name obfuscation only. No shrinking or optimization; renamed classes are repackaged into one package.
-dontshrink
-dontoptimize
-repackageclasses 'dev.nandi0813.practice.o'
-allowaccessmodification
-dontnote
-dontusemixedcaseclassnames

-keepattributes Signature,InnerClasses,EnclosingMethod,Exceptions,*Annotation*,SourceFile,LineNumberTable,Record,PermittedSubclasses,NestHost,NestMembers
-renamesourcefileattribute SourceFile

# Plugin entry point referenced by plugin.yml
-keep class dev.nandi0813.practice.ZonePractice

# Stored by class name in yml files
-keep class * implements org.bukkit.configuration.serialization.ConfigurationSerializable {
    public <init>(java.util.Map);
    public static ** deserialize(java.util.Map);
    public static ** valueOf(java.util.Map);
}

# Enum constants are read from and written to config files by name
-keepclassmembers enum * {
    <fields>;
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Bukkit resolves custom-event handler lists by the exact method name getHandlerList().
-keepclassmembers class * extends org.bukkit.event.Event {
    public static org.bukkit.event.HandlerList getHandlerList();
}
