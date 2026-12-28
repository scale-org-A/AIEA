package com.eduaudit.be.service.course;

import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.InflaterInputStream;

@Component
public class SyllabusPdfExtractor {

    private static final Pattern STREAM_PATTERN = Pattern.compile("stream\\r?\\n(.*?)\\r?\\nendstream", Pattern.DOTALL);
    private static final Pattern TEXT_TOKEN_PATTERN = Pattern.compile("(\\((?:\\\\.|[^\\\\()])*\\)|<[^>]+>)\\s*(?:Tj|')");
    private static final Pattern TEXT_ARRAY_PATTERN = Pattern.compile("\\[(.*?)\\]\\s*TJ", Pattern.DOTALL);
    private static final Pattern ARRAY_TOKEN_PATTERN = Pattern.compile("(\\((?:\\\\.|[^\\\\()])*\\)|<[^>]+>)");
    private static final int STREAM_HEADER_SCAN_LIMIT = 512;
    private static final int MAX_EXTRACTED_CHARS = 20_000;

    public String extract(byte[] pdfBytes) {
        if (pdfBytes == null || pdfBytes.length == 0) {
            return "";
        }

        String document = new String(pdfBytes, StandardCharsets.ISO_8859_1);
        List<String> fragments = new ArrayList<>();

        Matcher streamMatcher = STREAM_PATTERN.matcher(document);
        while (streamMatcher.find()) {
            byte[] streamBytes = streamMatcher.group(1).getBytes(StandardCharsets.ISO_8859_1);
            byte[] parsedBytes = maybeInflateStream(document, streamMatcher.start(), streamBytes);
            collectTextFragments(parsedBytes, fragments);
            if (joinedLength(fragments) >= MAX_EXTRACTED_CHARS) {
                break;
            }
        }

        if (fragments.isEmpty()) {
            collectTextFragments(pdfBytes, fragments);
        }

        return normalize(joinFragments(fragments));
    }

    private byte[] maybeInflateStream(String document, int streamStart, byte[] streamBytes) {
        if (!containsFlateDecodeHint(document, streamStart)) {
            return streamBytes;
        }

        try (InflaterInputStream inflater = new InflaterInputStream(new ByteArrayInputStream(streamBytes));
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            inflater.transferTo(out);
            byte[] inflated = out.toByteArray();
            return inflated.length > 0 ? inflated : streamBytes;
        } catch (IOException e) {
            return streamBytes;
        }
    }

    private boolean containsFlateDecodeHint(String document, int streamStart) {
        int fromIndex = Math.max(0, streamStart - STREAM_HEADER_SCAN_LIMIT);
        String header = document.substring(fromIndex, streamStart);
        return header.contains("/FlateDecode");
    }

    private void collectTextFragments(byte[] contentBytes, List<String> fragments) {
        String content = new String(contentBytes, StandardCharsets.ISO_8859_1);
        Matcher tokenMatcher = TEXT_TOKEN_PATTERN.matcher(content);
        while (tokenMatcher.find()) {
            String fragment = decodePdfToken(tokenMatcher.group(1));
            if (!fragment.isBlank()) {
                fragments.add(fragment);
            }
        }

        Matcher arrayMatcher = TEXT_ARRAY_PATTERN.matcher(content);
        while (arrayMatcher.find()) {
            String arrayContent = arrayMatcher.group(1);
            Matcher arrayTokenMatcher = ARRAY_TOKEN_PATTERN.matcher(arrayContent);
            while (arrayTokenMatcher.find()) {
                String fragment = decodePdfToken(arrayTokenMatcher.group(1));
                if (!fragment.isBlank()) {
                    fragments.add(fragment);
                }
            }
        }
    }

    private String decodePdfToken(String token) {
        if (token == null || token.length() < 2) {
            return "";
        }

        byte[] raw;
        if (token.startsWith("(") && token.endsWith(")")) {
            raw = decodeLiteralString(token.substring(1, token.length() - 1));
        } else if (token.startsWith("<") && token.endsWith(">")) {
            raw = decodeHexString(token.substring(1, token.length() - 1));
        } else {
            return "";
        }

        return decodeText(raw);
    }

    private byte[] decodeLiteralString(String value) {
        ByteArrayOutputStream out = new ByteArrayOutputStream(value.length());
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            if (ch != '\\') {
                out.write((byte) ch);
                continue;
            }

            if (i + 1 >= value.length()) {
                break;
            }

            char next = value.charAt(++i);
            switch (next) {
                case 'n' -> out.write('\n');
                case 'r' -> out.write('\r');
                case 't' -> out.write('\t');
                case 'b' -> out.write('\b');
                case 'f' -> out.write('\f');
                case '(' -> out.write('(');
                case ')' -> out.write(')');
                case '\\' -> out.write('\\');
                case '\r' -> {
                    if (i + 1 < value.length() && value.charAt(i + 1) == '\n') {
                        i++;
                    }
                }
                case '\n' -> {
                    // Line continuation.
                }
                default -> {
                    if (isOctalDigit(next)) {
                        int octalValue = next - '0';
                        int digits = 1;
                        while (digits < 3 && i + 1 < value.length() && isOctalDigit(value.charAt(i + 1))) {
                            octalValue = (octalValue * 8) + (value.charAt(++i) - '0');
                            digits++;
                        }
                        out.write(octalValue & 0xFF);
                    } else {
                        out.write((byte) next);
                    }
                }
            }
        }
        return out.toByteArray();
    }

    private byte[] decodeHexString(String value) {
        String normalized = value.replaceAll("\\s+", "");
        if ((normalized.length() & 1) == 1) {
            normalized = normalized + "0";
        }

        ByteArrayOutputStream out = new ByteArrayOutputStream(normalized.length() / 2);
        for (int i = 0; i < normalized.length(); i += 2) {
            int high = Character.digit(normalized.charAt(i), 16);
            int low = Character.digit(normalized.charAt(i + 1), 16);
            if (high < 0 || low < 0) {
                return new byte[0];
            }
            out.write((high << 4) + low);
        }
        return out.toByteArray();
    }

    private String decodeText(byte[] raw) {
        if (raw.length >= 2) {
            if ((raw[0] & 0xFF) == 0xFE && (raw[1] & 0xFF) == 0xFF) {
                return new String(raw, 2, raw.length - 2, StandardCharsets.UTF_16BE);
            }
            if ((raw[0] & 0xFF) == 0xFF && (raw[1] & 0xFF) == 0xFE) {
                return new String(raw, 2, raw.length - 2, StandardCharsets.UTF_16LE);
            }
        }

        if (looksLikeUtf16(raw, true)) {
            return new String(raw, StandardCharsets.UTF_16BE);
        }
        if (looksLikeUtf16(raw, false)) {
            return new String(raw, StandardCharsets.UTF_16LE);
        }

        return new String(raw, StandardCharsets.ISO_8859_1);
    }

    private boolean looksLikeUtf16(byte[] raw, boolean bigEndian) {
        if (raw.length < 4 || (raw.length & 1) == 1) {
            return false;
        }

        int zeroCount = 0;
        int pairedCount = 0;
        for (int i = bigEndian ? 1 : 0; i < raw.length; i += 2) {
            if (raw[i] == 0) {
                zeroCount++;
            }
            pairedCount++;
        }
        return pairedCount > 0 && zeroCount >= Math.max(2, pairedCount / 3);
    }

    private boolean isOctalDigit(char ch) {
        return ch >= '0' && ch <= '7';
    }

    private String joinFragments(List<String> fragments) {
        StringBuilder sb = new StringBuilder();
        for (String fragment : fragments) {
            if (fragment == null || fragment.isBlank()) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append(fragment.trim());
            if (sb.length() >= MAX_EXTRACTED_CHARS) {
                break;
            }
        }
        return sb.toString();
    }

    private int joinedLength(List<String> fragments) {
        int total = 0;
        for (String fragment : fragments) {
            if (fragment != null) {
                total += fragment.length();
            }
        }
        return total;
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return value.replaceAll("\\s+", " ").trim();
    }
}
