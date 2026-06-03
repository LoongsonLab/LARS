package lars.web;

/**
 * 记录 Swing {@link lars.venus.DataSegmentWindow} 当前显示的地址范围（段 + 首行字节地址），
 * 供 {@link WebExecuteSnapshot} 构建与桌面一致的数据段视图，并通过快照 JSON 的 {@code guiDataView} 同步 Web 前端。
 * <p>
 * 与桌面 combo 顺序一致：extern, data, heap, stack, text, kdata, mmio。
 */
public final class GuiDataSegmentViewMirror {

    private static final String[] SEGMENT_KEYS = {
            "extern", "data", "heap", "stack", "text", "kdata", "mmio"
    };

    private static volatile boolean active;
    private static volatile String segment = "data";
    /** 表格左上角第一个单元对应的字节地址，与 {@link lars.venus.DataSegmentWindow#firstAddress} 一致 */
    private static volatile long firstAddress = -1;

    private GuiDataSegmentViewMirror() {}

    public static void clear() {
        WebSessionDataViewState.clearedDefaults().applyToStatics();
    }

    public static boolean isActive() {
        return active;
    }

    public static String getSegment() {
        return segment;
    }

    public static long getFirstAddress() {
        return firstAddress;
    }

    /**
     * 在桌面数据段表格刷新后调用（切换段、Prev/Next、高亮跳转等最终都会走到
     * {@link lars.venus.DataSegmentWindow#updateModelForMemoryRange}）。
     */
    public static void updateFromGui(long firstAddr, int comboBoxIndex) {
        if (comboBoxIndex < 0 || comboBoxIndex >= SEGMENT_KEYS.length) {
            return;
        }
        String newSeg = SEGMENT_KEYS[comboBoxIndex];
        long prevFa = firstAddress;
        boolean changed = !active || !newSeg.equals(segment) || firstAddr != prevFa;
        segment = newSeg;
        firstAddress = firstAddr;
        active = true;
        if (changed) {
            WebExecuteSnapshot.notifyGuiRefreshedFromSwing();
        }
    }

    /**
     * PRD「视图态」：桌面数据段窗口首地址/段选择在 Web 多用户下须按会话恢复，
     * 否则 A 的 GET 可能读到 B 单步期间刷新的 {@link #active}/{@link #firstAddress}。
     */
    public record WebSessionDataViewState(boolean viewActive, String viewSegment, long viewFirstAddress) {

        public static WebSessionDataViewState clearedDefaults() {
            return new WebSessionDataViewState(false, "data", -1L);
        }

        public static WebSessionDataViewState captureFromStatics() {
            String seg = segment != null ? segment : "data";
            return new WebSessionDataViewState(active, seg, firstAddress);
        }

        public void applyToStatics() {
            GuiDataSegmentViewMirror.active = viewActive;
            GuiDataSegmentViewMirror.segment = viewSegment != null ? viewSegment : "data";
            GuiDataSegmentViewMirror.firstAddress = viewFirstAddress;
        }
    }
}
