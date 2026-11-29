package grami.qol.client;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

/** Turns text with colour codes (&6 or \u00a76) into a Component. */
final class LegacyText {
    private LegacyText() {}

    static MutableComponent parse(String in) {
        MutableComponent out = Component.empty();
        Style style = Style.EMPTY;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < in.length(); i++) {
            char ch = in.charAt(i);
            if ((ch == '\u00a7' || ch == '&') && i + 1 < in.length()) {
                ChatFormatting f = ChatFormatting.getByCode(Character.toLowerCase(in.charAt(i + 1)));
                if (f != null) {
                    if (sb.length() > 0) {
                        out.append(Component.literal(sb.toString()).withStyle(style));
                        sb.setLength(0);
                    }
                    if (f == ChatFormatting.RESET) style = Style.EMPTY;
                    else if (f == ChatFormatting.BOLD || f == ChatFormatting.ITALIC || f == ChatFormatting.UNDERLINE || f == ChatFormatting.STRIKETHROUGH || f == ChatFormatting.OBFUSCATED) style = style.applyFormat(f);
                    else style = Style.EMPTY.applyFormat(f);
                    i++;
                    continue;
                }
            }
            sb.append(ch);
        }
        if (sb.length() > 0) out.append(Component.literal(sb.toString()).withStyle(style));
        return out;
    }
}
