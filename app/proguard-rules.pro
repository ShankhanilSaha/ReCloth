# Project-specific R8 rules. Libraries (kotlinx.serialization, Navigation, Firebase, Coil)
# ship their own consumer rules; only what they don't cover goes here.

# Credential Manager loads its Play Services provider reflectively.
-if class androidx.credentials.CredentialManager
-keep class androidx.credentials.playservices.** {
  *;
}

# Keep source file names and line numbers so release crash stack traces stay readable.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
