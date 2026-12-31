package com.example.cafeapp;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Turns text lines recognised in a menu photo into item names and prices. */
public final class MenuTextParser {
    /** A name, optional dots or dashes, optional "Rs.", then a price such as 450 or 450/- */
    private static final Pattern NAME_PRICE = Pattern.compile(
            "^(.*?\\p{L}{2}.*?)[\\s.\\-:_]*(?:(?:Rs|PKR)\\.?)?\\s*(\\d{2,5})(?:\\.00|\\s*/[-=])?$",
            Pattern.CASE_INSENSITIVE);

    private MenuTextParser() { }

    /** A piece of text and its position in the image. */
    public static class TextPiece {
        final String text;
        final int left, top, bottom;

        public TextPiece(String text, int left, int top, int bottom) {
            this.text = text;
            this.left = left;
            this.top = top;
            this.bottom = bottom;
        }

        int middle() {
            return (top + bottom) / 2;
        }
    }

    public static List<CafeItem> parse(List<TextPiece> pieces) {
        List<CafeItem> items = new ArrayList<>();
        for (String row : joinRows(pieces)) {
            Matcher matcher = NAME_PRICE.matcher(row.trim());
            if (matcher.matches()) {
                CafeItem item = new CafeItem();
                item.name = matcher.group(1).trim();
                item.price = Integer.parseInt(matcher.group(2));
                item.category = "";
                item.description = "";
                items.add(item);
            }
        }
        return items;
    }

    /** Names and prices are often separate columns, so pieces at the same height are joined. */
    private static List<String> joinRows(List<TextPiece> pieces) {
        List<TextPiece> sorted = new ArrayList<>(pieces);
        Collections.sort(sorted, (a, b) -> Integer.compare(a.middle(), b.middle()));
        List<String> rows = new ArrayList<>();
        List<TextPiece> row = new ArrayList<>();
        for (TextPiece piece : sorted) {
            if (!row.isEmpty()) {
                TextPiece first = row.get(0);
                int halfHeight = (first.bottom - first.top) / 2;
                if (piece.middle() - first.middle() > halfHeight) {
                    rows.add(joinRow(row));
                    row.clear();
                }
            }
            row.add(piece);
        }
        if (!row.isEmpty()) rows.add(joinRow(row));
        return rows;
    }

    private static String joinRow(List<TextPiece> row) {
        Collections.sort(row, (a, b) -> Integer.compare(a.left, b.left));
        StringBuilder text = new StringBuilder();
        for (TextPiece piece : row) {
            if (text.length() > 0) text.append(' ');
            text.append(piece.text);
        }
        return text.toString();
    }
}
