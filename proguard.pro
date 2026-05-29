# 1. Общие настройки стабильности
-ignorewarnings
-dontshrink
-dontoptimize
-dontnote
-dontwarn

# 2. МИКСИНЫ (Самое важное!)
# Мы полностью отключаем обфусцирование и любые изменения в пакете миксинов.
# Миксины должны остаться в исходном виде, иначе они не свяжутся с игрой.
-keep class fun.nightvisuals.mixin.** { *; }
-keep interface fun.nightvisuals.mixin.** { *; }

# 3. ТОЧКА ВХОДА (Fabric Loader)
-keep class fun.nightvisuals.client.NightVisuals { *; }
-keep class * implements net.fabricmc.api.ClientModInitializer { *; }

# 4. GUI И КОМПОНЕНТЫ
# Поскольку твой GUI завязан на рендере и анимациях, его лучше тоже не трогать сильно,
# чтобы не сломать отрисовку шрифтов и панелей.
-keep class fun.nightvisuals.gui.** { *; }
-keep class fun.nightvisuals.settings.** { *; }

# 5. ЧТО МЫ ОБФУСЦИРУЕМ (Твоя логика)
# Здесь мы разрешаем переименовывать модули и защиту.
-keep,allowobfuscation class fun.nightvisuals.module.** { *; }
-keep,allowobfuscation class fun.nightvisuals.protection.** { *; }
-keep,allowobfuscation class fun.nightvisuals.utils.** { *; }

# 6. СОХРАНЕНИЕ АТРИБУТОВ И РЕСУРСОВ
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,SourceFile,LineNumberTable
-adaptresourcefilenames
-adaptresourcefilecontents fabric.mod.json,**.mixins.json