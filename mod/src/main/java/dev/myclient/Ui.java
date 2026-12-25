package dev.myclient;

import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Гладкий шрифт клиента. */
final class Ui {
    static final Style STYLE = Style.EMPTY.withFont(new StyleSpriteSource.Font(Identifier.of("myclient", "ui")));

    private Ui() {}

    static MutableText text(String s) {
        return Text.literal(s).setStyle(STYLE);
    }
}
