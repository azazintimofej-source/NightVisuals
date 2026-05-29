package fun.nightvisuals.utils;

import fun.nightvisuals.module.utilities.NameProtect;
import net.minecraft.text.*;

import java.util.ArrayList;
import java.util.List;

public class TextUtils {

    public static Text replaceText(Text text) {
        if (text == null) return null;
        MutableText replaced = replaceInText(text.copy());
        return replaced != null ? replaced : text;
    }

    public static MutableText replaceInText(MutableText text) {
        try {
            boolean changed = false;
            MutableText newText = null;

            TextContent content = text.getContent();

            if (content instanceof PlainTextContent.Literal literal) {
                String raw = literal.string();
                if (raw != null) {
                    // Стрипаем §-коды для сравнения
                    String strippedRaw = NameProtect.stripFormatting(raw);
                    String realName = NameProtect.getRealName();
                    if (realName != null && strippedRaw.toLowerCase().contains(realName.toLowerCase())) {
                        String fakeName = NameProtect.customName.get() ? NameProtect.name.getValue() : "nightvisuals.fun";
                        // Заменяем в оригинале (с §-кодами) через умный паттерн
                        String replaced = NameProtect.buildNamePattern(realName).matcher(raw).replaceAll(
                                java.util.regex.Matcher.quoteReplacement(fakeName)
                        );
                        if (!replaced.equals(raw)) {
                            newText = Text.literal(replaced).setStyle(text.getStyle());
                            changed = true;
                        }
                    }
                }
            } else if (content instanceof TranslatableTextContent translatable) {
                Object[] args = translatable.getArgs();
                Object[] newArgs = new Object[args.length];
                boolean argsChanged = false;

                for (int i = 0; i < args.length; i++) {
                    if (args[i] instanceof MutableText mutableArg) {
                        MutableText replacedArg = replaceInText(mutableArg);
                        if (replacedArg != null) {
                            newArgs[i] = replacedArg;
                            argsChanged = true;
                        } else {
                            newArgs[i] = args[i];
                        }
                    } else if (args[i] instanceof Text textArg) {
                        // Обработка немутабельных Text аргументов
                        MutableText replacedArg = replaceInText(textArg.copy());
                        if (replacedArg != null) {
                            newArgs[i] = replacedArg;
                            argsChanged = true;
                        } else {
                            newArgs[i] = args[i];
                        }
                    } else if (args[i] instanceof String str) {
                        String replaced = NameProtect.replace(str);
                        if (replaced != null && !replaced.equals(str)) {
                            newArgs[i] = replaced;
                            argsChanged = true;
                        } else {
                            newArgs[i] = args[i];
                        }
                    } else {
                        newArgs[i] = args[i];
                    }
                }

                if (argsChanged) {
                    newText = Text.translatable(translatable.getKey(), newArgs)
                            .setStyle(text.getStyle());
                    changed = true;
                }
            }
            // Для ScoreTextContent, SelectorTextContent и др. —
            // getString() уже разрешает их в plain text,
            // поэтому замена произойдёт на уровне выше (в TextRenderer/DrawContext миксине)

            if (newText == null) {
                newText = MutableText.of(content).setStyle(text.getStyle());
            }

            // Обработка siblings
            List<Text> oldSiblings = new ArrayList<>(text.getSiblings());
            // НЕ копируем siblings из newText — начинаем с чистого листа
            newText.getSiblings().clear();

            for (Text sibling : oldSiblings) {
                MutableText replacedSibling = replaceInText(sibling.copy());
                if (replacedSibling != null) {
                    newText.append(replacedSibling);
                    changed = true;
                } else {
                    newText.append(sibling);
                }
            }

            return changed ? newText : null;
        } catch (Exception e) {
            return null;
        }
    }
}
