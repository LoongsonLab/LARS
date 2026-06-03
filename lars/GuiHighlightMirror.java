package lars;

import lars.loongarch.hardware.AccessNotice;
import lars.loongarch.hardware.Coprocessor0;
import lars.loongarch.hardware.FloatingRegister;
import lars.loongarch.hardware.Register64;
import lars.loongarch.hardware.RegisterFile64;

/**
 * 镜像 Swing Execute 窗中与「最后一次内存访问 / 最后一次寄存器写入」相关的高亮状态，
 * 供 Web 快照拉取，语义对齐 {@link lars.venus.DataSegmentWindow} 与 {@link lars.venus.RegistersWindow}
 * 的观察者逻辑（而非与上一 HTTP 响应做 diff）。
 */
public final class GuiHighlightMirror {

    private GuiHighlightMirror() {}

    public static volatile long lastMemoryAccessAddress = -1;
    public static volatile int lastMemoryAccessType = AccessNotice.READ;
    public static volatile int lastMemoryAccessLength;

    /** 与 Web 快照 registers 一致：{@code int} | {@code float} | {@code ctrl} */
    public static volatile String lastRegisterTab = "int";
    /**
     * 与快照中寄存器行的 key 一致（如 {@code $r4#4}、{@code f0#0}）。
     * 整数 tab 仅随 {@code regFile[0..31]} 写入更新，不包含 PC/稳定计数器（与 Swing 整数窗只对 GPR 挂观察者一致）。
     */
    public static volatile String lastRegisterKey = "";

    public static void clear() {
        WebSessionHighlightState.clearedDefaults().applyToStatics();
    }

    public static void onMemoryAccess(int type, long address, int length) {
        lastMemoryAccessAddress = address;
        lastMemoryAccessType = type;
        lastMemoryAccessLength = length;
    }

    public static void onRegister64Write(Register64 r) {
        if (RegisterFile64.tryRecordIntHighlight(r)) {
            return;
        }
        Coprocessor0.tryRecordHighlight(r);
    }

    public static void onFloatingRegisterWrite(FloatingRegister r) {
        lastRegisterTab = "float";
        lastRegisterKey = r.getName() + "#" + r.getNumber();
    }

    /**
     * PRD「瞬时高亮态」：多 Web 会话下由 {@link lars.web.WebExecutionSession} 在 mount/unmount 时
     * 捕获与恢复，避免用户 B 单步后静态镜像残留导致用户 A 的数据段高亮/寄存器高亮串线。
     */
    public record WebSessionHighlightState(
            long memoryAccessAddress,
            int memoryAccessType,
            int memoryAccessLength,
            String registerTab,
            String registerKey) {

        public static WebSessionHighlightState clearedDefaults() {
            return new WebSessionHighlightState(-1, AccessNotice.READ, 0, "int", "");
        }

        public static WebSessionHighlightState captureFromStatics() {
            String tab = lastRegisterTab;
            if (tab == null || tab.isEmpty()) {
                tab = "int";
            }
            String key = lastRegisterKey != null ? lastRegisterKey : "";
            return new WebSessionHighlightState(
                    lastMemoryAccessAddress,
                    lastMemoryAccessType,
                    lastMemoryAccessLength,
                    tab,
                    key);
        }

        /** 将本会话保存的高亮态写回 JVM 静态量（仅在已挂载该会话时调用）。 */
        public void applyToStatics() {
            lastMemoryAccessAddress = memoryAccessAddress;
            lastMemoryAccessType = memoryAccessType;
            lastMemoryAccessLength = memoryAccessLength;
            lastRegisterTab = registerTab == null || registerTab.isEmpty() ? "int" : registerTab;
            lastRegisterKey = registerKey == null ? "" : registerKey;
        }
    }
}
