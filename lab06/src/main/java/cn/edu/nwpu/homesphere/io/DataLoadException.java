package cn.edu.nwpu.homesphere.io;

import java.io.IOException;

/**
 * 带行号的 household.dat 格式或数据校验错误。
 */
public final class DataLoadException extends IOException {
    private final int lineNumber;

    public DataLoadException(int lineNumber, String message, Throwable cause) {
        super(lineNumber > 0 ? "第 " + lineNumber + " 行：" + message : message, cause);
        this.lineNumber = lineNumber;
    }

    public int getLineNumber() {
        return lineNumber;
    }
}
