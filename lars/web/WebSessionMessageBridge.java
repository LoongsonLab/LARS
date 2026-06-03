package lars.web;

/**
 * Web 多会话下将 {@link lars.venus.MessagesPane#postLarsMessage(String)} /
 * {@link lars.venus.MessagesPane#postRunMessage(String)} 路由到当前挂载会话的
 * {@link WebSessionMessageBuffers}；由 {@link WebSessionManager#mount(WebExecutionSession)} /
 * {@link WebSessionManager#unmount(WebExecutionSession)} 绑定与解绑。
 */
public final class WebSessionMessageBridge {

    private static volatile WebSessionMessageBuffers bound;

    private WebSessionMessageBridge() {
    }

    static void bind(WebSessionMessageBuffers buffers) {
        bound = buffers;
    }

    public static boolean isActive() {
        return bound != null;
    }

    public static void appendLars(String message) {
        WebSessionMessageBuffers b = bound;
        if (b != null) {
            b.appendLars(message);
        }
    }

    public static void appendRun(String message) {
        WebSessionMessageBuffers b = bound;
        if (b != null) {
            b.appendRun(message);
        }
    }

    public static void clearLars() {
        WebSessionMessageBuffers b = bound;
        if (b != null) {
            b.clearLars();
        }
    }

    public static void clearRun() {
        WebSessionMessageBuffers b = bound;
        if (b != null) {
            b.clearRun();
        }
    }
}
