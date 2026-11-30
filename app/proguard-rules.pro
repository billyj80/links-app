# Intentionally minimal.
# Kotlin serialization 1.8.0 supplies consumer rules for generated serializers.
# Avoid blanket keep rules for androidx.compose, MainActivity, or the whole data
# package: those prevent R8 from removing unused Compose code and icon vectors.
