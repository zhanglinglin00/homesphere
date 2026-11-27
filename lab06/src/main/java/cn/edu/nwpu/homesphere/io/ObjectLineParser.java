package cn.edu.nwpu.homesphere.io;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 解析 {@code Type{key=value, ...}} 记录及嵌套对象数组。
 *
 * <p>仅在引号之外、嵌套深度为零时识别逗号和等号，因此支持
 * {@code actions=[DeviceAction{...}, ...]} 等记录。</p>
 */
public final class ObjectLineParser {
    private ObjectLineParser() {
    }

    public static ObjectRecord parse(String source) {
        if (source == null || source.isBlank()) {
            throw new IllegalArgumentException("记录不能为空");
        }
        String text = source.strip();
        int openingBrace = text.indexOf('{');
        if (openingBrace < 1 || text.charAt(text.length() - 1) != '}') {
            throw new IllegalArgumentException("记录必须符合 Type{...} 格式");
        }
        String typeName = text.substring(0, openingBrace).strip();
        if (!typeName.matches("[A-Za-z][A-Za-z0-9_]*")) {
            throw new IllegalArgumentException("记录类型名称无效: " + typeName);
        }
        String body = text.substring(openingBrace + 1, text.length() - 1);
        Map<String, String> attributes = new LinkedHashMap<>();
        for (String part : splitTopLevel(body)) {
            if (part.isBlank()) {
                throw new IllegalArgumentException("属性之间存在空字段");
            }
            int equals = indexOfTopLevelEquals(part);
            if (equals < 1) {
                throw new IllegalArgumentException("属性缺少名称或 '=': " + part.strip());
            }
            String name = part.substring(0, equals).strip();
            if (!name.matches("[A-Za-z][A-Za-z0-9_]*")) {
                throw new IllegalArgumentException("属性名无效: " + name);
            }
            if (attributes.containsKey(name)) {
                throw new IllegalArgumentException("属性重复: " + name);
            }
            attributes.put(name, decodeValue(part.substring(equals + 1).strip()));
        }
        return new ObjectRecord(typeName, attributes);
    }

    public static List<ObjectRecord> parseArray(String source) {
        if (source == null) {
            throw new IllegalArgumentException("数组不能为空");
        }
        String text = source.strip();
        if (text.length() < 2 || text.charAt(0) != '[' || text.charAt(text.length() - 1) != ']') {
            throw new IllegalArgumentException("数组必须使用 '[' 和 ']' 包围");
        }
        String body = text.substring(1, text.length() - 1);
        if (body.isBlank()) {
            return List.of();
        }
        List<ObjectRecord> records = new ArrayList<>();
        for (String part : splitTopLevel(body)) {
            if (part.isBlank()) {
                throw new IllegalArgumentException("数组中存在空元素");
            }
            records.add(parse(part));
        }
        return List.copyOf(records);
    }

    private static List<String> splitTopLevel(String source) {
        List<String> parts = new ArrayList<>();
        Deque<Character> delimiters = new ArrayDeque<>();
        StringBuilder current = new StringBuilder();
        boolean quoted = false;
        boolean escaped = false;

        for (int index = 0; index < source.length(); index++) {
            char character = source.charAt(index);
            if (quoted) {
                current.append(character);
                if (escaped) {
                    escaped = false;
                } else if (character == '\\') {
                    escaped = true;
                } else if (character == '\'') {
                    quoted = false;
                }
                continue;
            }
            if (character == '\'') {
                quoted = true;
                current.append(character);
                continue;
            }
            if (character == '{' || character == '[') {
                delimiters.push(character);
                current.append(character);
                continue;
            }
            if (character == '}' || character == ']') {
                if (delimiters.isEmpty() || !matches(delimiters.pop(), character)) {
                    throw new IllegalArgumentException("括号不匹配: " + character);
                }
                current.append(character);
                continue;
            }
            if (character == ',' && delimiters.isEmpty()) {
                parts.add(current.toString());
                current.setLength(0);
            } else {
                current.append(character);
            }
        }
        if (quoted || escaped) {
            throw new IllegalArgumentException("引号未闭合或转义字符不完整");
        }
        if (!delimiters.isEmpty()) {
            throw new IllegalArgumentException("括号未闭合");
        }
        parts.add(current.toString());
        return parts;
    }

    private static int indexOfTopLevelEquals(String source) {
        Deque<Character> delimiters = new ArrayDeque<>();
        boolean quoted = false;
        boolean escaped = false;
        for (int index = 0; index < source.length(); index++) {
            char character = source.charAt(index);
            if (quoted) {
                if (escaped) {
                    escaped = false;
                } else if (character == '\\') {
                    escaped = true;
                } else if (character == '\'') {
                    quoted = false;
                }
                continue;
            }
            if (character == '\'') {
                quoted = true;
            } else if (character == '{' || character == '[') {
                delimiters.push(character);
            } else if (character == '}' || character == ']') {
                if (delimiters.isEmpty() || !matches(delimiters.pop(), character)) {
                    throw new IllegalArgumentException("括号不匹配: " + character);
                }
            } else if (character == '=' && delimiters.isEmpty()) {
                return index;
            }
        }
        return -1;
    }

    private static boolean matches(char opening, char closing) {
        return opening == '{' && closing == '}' || opening == '[' && closing == ']';
    }

    private static String decodeValue(String value) {
        if (value.isEmpty()) {
            throw new IllegalArgumentException("属性值不能为空");
        }
        if (value.charAt(0) != '\'') {
            return value;
        }
        if (value.length() < 2 || value.charAt(value.length() - 1) != '\'') {
            throw new IllegalArgumentException("单引号文本未闭合");
        }
        StringBuilder decoded = new StringBuilder(value.length() - 2);
        for (int index = 1; index < value.length() - 1; index++) {
            char character = value.charAt(index);
            if (character == '\\') {
                if (++index >= value.length() - 1) {
                    throw new IllegalArgumentException("字符串转义不完整");
                }
                char escaped = value.charAt(index);
                if (escaped != '\\' && escaped != '\'') {
                    throw new IllegalArgumentException("不支持的字符串转义: \\" + escaped);
                }
                decoded.append(escaped);
            } else if (character == '\'') {
                throw new IllegalArgumentException("字符串中的单引号必须转义");
            } else {
                decoded.append(character);
            }
        }
        return decoded.toString();
    }
}
