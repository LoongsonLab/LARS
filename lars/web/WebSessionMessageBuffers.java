package lars.web;

import lars.Globals;

/**
 * PRD §4.2 / §6.2：每个 Web 执行会话独占的 Lars Messages 与 Run I/O 字符流，
 * 与桌面 {@link lars.venus.MessagesPane} 的 JTextArea 解耦，避免多用户共读同一缓冲。
 */
public final class WebSessionMessageBuffers {

    private final Object lock = new Object();
    private final StringBuilder lars = new StringBuilder();
    private final StringBuilder run = new StringBuilder();

    private static void trimIfNeeded(StringBuilder sb) {
        int max = Globals.maximumMessageCharacters;
        if (max <= 0) {
            return;
        }
        int cut = Math.max(1, max / 10);
        if (sb.length() > max) {
            sb.delete(0, Math.min(cut, sb.length()));
        }
    }

    public void appendLars(String message) {
        if (message == null || message.isEmpty()) {
            return;
        }
        synchronized (lock) {
            lars.append(message);
            trimIfNeeded(lars);
        }
    }

    public void appendRun(String message) {
        if (message == null || message.isEmpty()) {
            return;
        }
        synchronized (lock) {
            run.append(message);
            trimIfNeeded(run);
        }
    }

    public void clearLars() {
        synchronized (lock) {
            lars.setLength(0);
        }
    }

    public void clearRun() {
        synchronized (lock) {
            run.setLength(0);
        }
    }

    /** 供 {@link WebExecuteSnapshot} 组装 JSON；须与 post 使用同一把锁以保证读到一致快照 */
    public String getLarsText() {
        synchronized (lock) {
            return lars.toString();
        }
    }

    public String getRunText() {
        synchronized (lock) {
            return run.toString();
        }
    }
}
