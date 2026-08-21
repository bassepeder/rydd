# The backup file classes are only reached through their generated serializers.
-keepclassmembers @kotlinx.serialization.Serializable class app.rydd.data.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
