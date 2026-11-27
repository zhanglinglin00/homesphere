package cn.edu.nwpu.homesphere.io;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * 一条文本记录解析后的中间表示。
 */
public final class ObjectRecord {
    private final String typeName;
    private final Map<String, String> attributes;

    public ObjectRecord(String typeName, Map<String, String> attributes) {
        this.typeName = Objects.requireNonNull(typeName, "记录类型不能为空");
        this.attributes = Collections.unmodifiableMap(new LinkedHashMap<>(
                Objects.requireNonNull(attributes, "记录属性不能为空")));
    }

    public String getTypeName() {
        return typeName;
    }

    public Map<String, String> getAttributes() {
        return attributes;
    }

    public boolean has(String name) {
        return attributes.containsKey(name);
    }

    public String get(String name) {
        return attributes.get(name);
    }

    public String require(String name) {
        String value = attributes.get(name);
        if (value == null) {
            throw new IllegalArgumentException("缺少必填属性 '" + name + "'");
        }
        return value;
    }

    public int getInt(String name) {
        try {
            return Integer.parseInt(require(name));
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("属性 '" + name + "' 不是有效整数: " + attributes.get(name), exception);
        }
    }

    public double getDouble(String name) {
        try {
            double value = Double.parseDouble(require(name));
            if (!Double.isFinite(value)) {
                throw new NumberFormatException("数值必须为有限值");
            }
            return value;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("属性 '" + name + "' 不是有效数值: " + attributes.get(name), exception);
        }
    }

    public boolean getBoolean(String name) {
        String value = require(name);
        if ("true".equalsIgnoreCase(value)) {
            return true;
        }
        if ("false".equalsIgnoreCase(value)) {
            return false;
        }
        throw new IllegalArgumentException("属性 '" + name + "' 不是 true/false: " + value);
    }
}
