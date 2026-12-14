# Mantém construtores de ViewModels instanciados por reflexão no Compose
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    public <init>(...);
}

# Mantém classes do pacote principal do app contra ofuscação/remoção agressiva
-keep class com.mlptech.faverin.** { *; }

# Mantém metadados e anotações do Kotlin / Coroutines
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod