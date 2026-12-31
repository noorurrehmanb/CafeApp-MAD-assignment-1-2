package com.example.cafeapp;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;

/** Turns the text typed in the address bar into a URL. */
public final class AddressParser {
    private AddressParser() { }

    public static String toUrl(String input) {
        if (input.startsWith("https://")) return input;
        if (input.startsWith("http://")) return "https://" + input.substring(7);
        // A dot and no spaces looks like a website; anything else is a search
        if (input.contains(".") && !input.contains(" ")) return "https://" + input;
        try {
            return "https://www.google.com/search?q=" + URLEncoder.encode(input, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            throw new AssertionError(e); // UTF-8 always exists
        }
    }
}
