package lars.web;

import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.security.SecureRandom;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Web 匿名会话：HttpOnly Cookie、空闲回收、并发上限，与 PRD 第 6～7 节对齐。
 * <p>
 * 所有会触碰模拟器状态的请求在进入处理器前须先通过 {@link #prepareSession(HttpExchange)}，
 * 并在持有 {@link #GLOBAL_WEB_SIM_LOCK} 的前提下调用 {@link #mount(WebExecutionSession)} /
 * {@link #unmount(WebExecutionSession)}。
 * <p>
 * PRD v0.9 / FR-13：{@code POST /api/run/go} 在启动后台 {@link lars.simulator.Simulator.SimThread} 后会在
 * {@link lars.simulator.Simulator#joinSimThreadForWebApi()} 上长时间阻塞；此阶段内通过
 * {@link #goJoinExclusiveOwner} 标记「仅禁止其他 Cookie 会话 mount」，同会话的 {@code /api/run/stop}
 * 仍可进入锁并调用 {@code stopExecution}，避免 Stop 被 Go 占锁无限期排队。
 */
public final class WebSessionManager {

    /** 与 PRD 建议名一致；仅服务端解析，前端不可读 HttpOnly。 */
    public static final String COOKIE_NAME = "LARS_WEB_SESSION";

    /** 空闲超时（毫秒），默认 30 分钟 */
    private static final long IDLE_TIMEOUT_MS = parseLongProp("lars.web.sessionIdleMs", 30L * 60 * 1000);

    /** 最大并发会话数 */
    private static final int MAX_SESSIONS = (int) parseLongProp("lars.web.maxSessions", 256);

    private static final SecureRandom RNG = new SecureRandom();

    private static final ConcurrentHashMap<String, WebExecutionSession> SESSIONS = new ConcurrentHashMap<>();

    /**
     * 全局模拟器互斥：静态寄存器/协处理器/FileStatus 仍为进程级单份，请求在此锁内与会话内存绑定后执行。
     */
    public static final Object GLOBAL_WEB_SIM_LOCK = new Object();

    private static volatile WebExecutionSession currentlyMounted;

    /**
     * 非 null 表示：对应会话已 mount 且当前 HTTP 线程正在 {@link lars.simulator.Simulator#joinSimThreadForWebApi()}
     * 外等待仿真结束；其他会话在 {@link #mount} 前须在 {@link #GLOBAL_WEB_SIM_LOCK} 上 wait。
     */
    static volatile WebExecutionSession goJoinExclusiveOwner;

    private WebSessionManager() {
    }

    /** 另一会话处于 Go→join 长阻塞阶段时，本会话是否应阻塞在 mount 之前。 */
    static boolean isBlockedByForeignGoJoin(WebExecutionSession candidate) {
        WebExecutionSession o = goJoinExclusiveOwner;
        return o != null && o != candidate;
    }

    /** 当前是否为「本会话的 Go 正在 join」状态（用于 Stop 路径：不重复 unmount / 不与 Go 抢 join）。 */
    static boolean isGoJoinExclusiveFor(WebExecutionSession session) {
        return session != null && session == goJoinExclusiveOwner;
    }

    static void setGoJoinExclusiveOwner(WebExecutionSession session) {
        goJoinExclusiveOwner = session;
    }

    static void clearGoJoinExclusiveOwnerNotifyAll() {
        goJoinExclusiveOwner = null;
        GLOBAL_WEB_SIM_LOCK.notifyAll();
    }

    private static long parseLongProp(String key, long def) {
        try {
            String p = System.getProperty(key);
            if (p == null || p.isBlank()) {
                return def;
            }
            return Long.parseLong(p.trim());
        } catch (Exception e) {
            return def;
        }
    }

    private static String readCookieToken(HttpExchange ex) {
        String header = ex.getRequestHeaders().getFirst("Cookie");
        if (header == null || header.isEmpty()) {
            return null;
        }
        String needle = COOKIE_NAME + "=";
        for (String part : header.split(";")) {
            String p = part.trim();
            if (p.startsWith(needle)) {
                return p.substring(needle.length()).trim();
            }
        }
        return null;
    }

    private static String newToken() {
        byte[] b = new byte[32];
        RNG.nextBytes(b);
        StringBuilder sb = new StringBuilder(64);
        for (byte value : b) {
            sb.append(String.format("%02x", value));
        }
        return sb.toString();
    }

    static String buildSetCookieHeader(String token) {
        // 本地 HTTP 开发不设 Secure；HTTPS 部署可由反向代理改写 Cookie 属性
        return COOKIE_NAME + "=" + token
                + "; Path=/; HttpOnly; SameSite=Lax; Max-Age=" + (int) (IDLE_TIMEOUT_MS / 1000);
    }

    /**
     * 清除浏览器中的旧会话 Cookie，避免后端重启/会话回收后客户端一直携带无效 token 导致永远无法建立新会话。
     */
    static String buildClearCookieHeader() {
        return COOKIE_NAME + "=; Path=/; HttpOnly; SameSite=Lax; Max-Age=0";
    }

    /**
     * 签发新匿名会话（检查并发上限），并在响应中写入 Set-Cookie。
     */
    private static WebExecutionSession issueNewSession(HttpExchange ex) throws IOException {
        if (SESSIONS.size() >= MAX_SESSIONS) {
            ApiServer.sendSessionPolicyError(ex, 503, "SESSION_LIMIT", "当前使用人数过多，请稍后再试。");
            return null;
        }
        String nt = newToken();
        WebExecutionSession session = new WebExecutionSession(nt);
        SESSIONS.put(nt, session);
        ex.getResponseHeaders().add("Set-Cookie", buildSetCookieHeader(nt));
        return session;
    }

    private static void vacuumExpired() {
        Iterator<Map.Entry<String, WebExecutionSession>> it = SESSIONS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, WebExecutionSession> e = it.next();
            if (e.getValue().isIdleBeyond(IDLE_TIMEOUT_MS)) {
                it.remove();
            }
        }
    }

    /**
     * 解析或创建会话，并在响应头中写入 Set-Cookie（新会话时）。
     * <p>
     * 当 {@code allowCreate==true} 时：若 Cookie 中的令牌在服务端已不存在（例如进程重启后内存会话表清空）
     * 或本会话已空闲超时，则<strong>静默签发新会话</strong>并覆盖 Set-Cookie，避免浏览器长期携带死令牌
     * 导致用户反复刷新仍得到「会话无效」且无法恢复。
     *
     * @param allowCreate 为 true 时，无 Cookie 或 Cookie 已失效均可建立新会话；为 false 时严格校验并可能下发清除 Cookie
     * @return 有效会话；失败时已写入 JSON 错误响应并返回 null
     */
    public static WebExecutionSession prepareSession(HttpExchange ex, boolean allowCreate) throws IOException {
        vacuumExpired();
        String token = readCookieToken(ex);
        if (token == null || token.isEmpty()) {
            if (!allowCreate) {
                ApiServer.sendSessionPolicyError(ex, 401, "SESSION_REQUIRED", "需要浏览器 Cookie 才能使用实验环境，请启用 Cookie 后刷新重试。");
                return null;
            }
            return issueNewSession(ex);
        }
        WebExecutionSession s = SESSIONS.get(token);
        // 令牌在映射中不存在：常见于后端重启、会话被 vacuum 移除，或用户复制了无效 Cookie
        if (s == null) {
            if (!allowCreate) {
                ex.getResponseHeaders().add("Set-Cookie", buildClearCookieHeader());
                ApiServer.sendSessionPolicyError(ex, 401, "SESSION_INVALID", "会话无效或已失效，请刷新页面。");
                return null;
            }
            return issueNewSession(ex);
        }
        if (s.isIdleBeyond(IDLE_TIMEOUT_MS)) {
            SESSIONS.remove(token);
            if (!allowCreate) {
                ex.getResponseHeaders().add("Set-Cookie", buildClearCookieHeader());
                ApiServer.sendSessionPolicyError(ex, 401, "SESSION_EXPIRED", "连接已过期，请刷新页面。");
                return null;
            }
            return issueNewSession(ex);
        }
        s.touch();
        return s;
    }

    /**
     * 在全局锁内将会话安装到静态 Globals（若已有其他会话已安装则先将其快照落盘）。
     */
    public static void mount(WebExecutionSession session) {
        if (currentlyMounted != null && currentlyMounted != session) {
            currentlyMounted.captureFromGlobals();
        }
        // PRD：Lars Messages / Run I/O 与会话绑定，须在 install 前绑定以便汇编/运行路径写入正确缓冲
        WebSessionMessageBridge.bind(session.getMessageBuffers());
        session.installIntoGlobals();
        currentlyMounted = session;
    }

    /**
     * 将当前会话从静态硬件快照回对象，并清除「当前已安装」标记（不切换回桌面内存，由 clearAll 处理）。
     */
    public static void unmount(WebExecutionSession session) {
        if (currentlyMounted == session) {
            session.captureFromGlobals();
            currentlyMounted = null;
            WebSessionMessageBridge.bind(null);
        }
    }

    /** 供 {@link ApiServer#stop()} 调用：移除所有 Web 会话并恢复桌面 Memory 绑定 */
    public static void shutdownAllSessions() {
        synchronized (GLOBAL_WEB_SIM_LOCK) {
            goJoinExclusiveOwner = null;
            SESSIONS.clear();
            if (currentlyMounted != null) {
                currentlyMounted.captureFromGlobals();
                currentlyMounted = null;
            }
            WebSessionMessageBridge.bind(null);
            WebExecutionSession.clearMemoryOverrideAndGlobalsPointer();
        }
    }

    /**
     * 当前已挂载的 Web 会话（仅在与 {@link #GLOBAL_WEB_SIM_LOCK} 配对的 mount～unmount 之间非 null），
     * 供 {@link WebExecuteSnapshot} 读取本会话独占消息缓冲。
     */
    static WebExecutionSession getMountedWebSessionOrNull() {
        return currentlyMounted;
    }
}
