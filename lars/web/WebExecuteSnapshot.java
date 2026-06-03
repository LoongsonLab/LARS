package lars.web;

import lars.*;
import lars.assembler.Symbol;
import lars.assembler.SymbolTable;
import lars.loongarch.hardware.*;
import lars.simulator.Simulator;
import lars.venus.FileStatus;
import lars.venus.NumberDisplayBaseChooser;
import lars.venus.RunAssembleAction;
import lars.venus.VenusUI;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 统一从模拟器 / 与桌面 Execute 窗一致的状态构建 JSON 快照，供 Web 端拉取。
 * 寄存器与数据段高亮与 Swing 一致，来自 {@link lars.GuiHighlightMirror}（最后一次寄存器写、最后一次内存访问），
 * 而非与上一 HTTP 响应做 diff。
 * Lars Messages / Run I/O 来自当前挂载 Web 会话的 {@link WebSessionMessageBuffers}（PRD §6.2），
 * 不再从全局 {@code MessagesPane} JTextArea 读取，避免多用户日志串线。
 * Program Labels（{@link #jsonLabels()}）在 Web 挂载下使用 {@link WebExecutionSession} 内保存的多文件列表，
 * 禁止仅依赖 {@link RunAssembleAction#getLoongArchprogramsToAssemble()} 进程级静态表（PRD FR-12）。
 * 桌面 GUI 在刷新 Execute 相关视图后应调用 {@link #notifyGuiRefreshedFromSwing()}，
 * Web 端可轮询 {@code guiSerial} 以同步仅发生在 Swing 上的操作。
 */
public final class WebExecuteSnapshot {

    private static final int DATA_ROWS_DEFAULT = 16;
    private static final int DATA_BYTES_PER_ROW = 32;

    private static final AtomicLong guiSerial = new AtomicLong(0);

    private WebExecuteSnapshot() {}

    public static void notifyGuiRefreshedFromSwing() {
        guiSerial.incrementAndGet();
    }

    public static void clearBaseline() {
        GuiHighlightMirror.clear();
        GuiDataSegmentViewMirror.clear();
        guiSerial.incrementAndGet();
    }

    /**
     * Web 请求解析后的数据段键（/api/execute/data、快照主数据区）。
     * PRD FR-11 / §6.2：须以客户端查询串为准，禁止用进程级 {@link GuiDataSegmentViewMirror} 覆盖他用户或撤销手选；
     * 桌面 Swing 视图仅通过 JSON 的 {@code guiDataView} 旁路字段反映。
     */
    public static String effectiveDataSegmentForRequest(String requestedSegment) {
        return (requestedSegment == null || requestedSegment.isBlank()) ? "data" : requestedSegment;
    }

    /** 与 {@link #effectiveDataSegmentForRequest} 相同策略：始终尊重请求中的分页偏移。 */
    public static int effectiveDataOffsetRowsForRequest(int requestedOffset) {
        return Math.max(0, requestedOffset);
    }

    private static int computeOffsetRowsFromFirstAddress(String segment, long firstAddress, int rowsCount) {
        long base = dataSegmentBase(segment, rowsCount);
        long delta = firstAddress - base;
        if (delta < 0) {
            return 0;
        }
        return (int) (delta / DATA_BYTES_PER_ROW);
    }

    private static String jsonGuiDataView(int rowsCount) {
        if (!GuiDataSegmentViewMirror.isActive()) {
            return "null";
        }
        String seg = GuiDataSegmentViewMirror.getSegment();
        long fa = GuiDataSegmentViewMirror.getFirstAddress();
        int off = computeOffsetRowsFromFirstAddress(seg, fa, rowsCount);
        return "{\"segment\":\"" + ApiServer.escapeJson(seg) + "\",\"offsetRows\":" + off
                + ",\"firstAddressRaw\":" + fa + "}";
    }

    public static String buildSnapshotJson(String segment, int offsetRows, int rowsCount) {
        if (segment == null || segment.isBlank()) {
            segment = "data";
        }
        if (offsetRows < 0) {
            offsetRows = 0;
        }
        if (rowsCount < 1) {
            rowsCount = DATA_ROWS_DEFAULT;
        }
        rowsCount = Math.min(32, Math.max(1, rowsCount));

        // PRD FR-11：主 data 块必须与 URL 中的 segment/offsetRows 一致，避免多会话下 Swing 镜像或
        // 其他会话恢复的 GuiDataSegmentViewMirror 覆盖当前 Web 用户在下拉中选中的段。
        String effSegment = segment;
        int effOffsetRows = offsetRows;

        StringBuilder sb = new StringBuilder(8192);
        sb.append("{\"guiSerial\":").append(guiSerial.get());
        sb.append(",\"summary\":");
        sb.append(jsonSummary());
        sb.append(",\"text\":");
        sb.append(jsonText());
        sb.append(",\"labels\":");
        sb.append(jsonLabels());
        sb.append(",\"data\":");
        sb.append(jsonDataAndDiff(effSegment, effOffsetRows, rowsCount));
        sb.append(",\"registers\":");
        sb.append(jsonRegistersAndDiff());
        sb.append(",\"lastMemoryAccess\":");
        sb.append(jsonLastMemoryAccessNav());
        sb.append(",\"guiDataView\":");
        sb.append(jsonGuiDataView(rowsCount));
        sb.append(",\"larsMessages\":");
        sb.append(jsonLarsMessages());
        sb.append(",\"runIo\":");
        sb.append(jsonRunIo());
        sb.append('}');
        return sb.toString();
    }

    /** 与 {@link lars.GuiHighlightMirror} 一致：最近一次内存读/写，供 Web 自动切换 Data 段页签与高亮 */
    private static String jsonLastMemoryAccessNav() {
        long addr = GuiHighlightMirror.lastMemoryAccessAddress;
        int len = GuiHighlightMirror.lastMemoryAccessLength > 0 ? GuiHighlightMirror.lastMemoryAccessLength : Memory.lastWriteLength;
        if (len <= 0 && addr >= 0) {
            len = Memory.WORD_LENGTH_BYTES;
        }
        int base = NumberDisplayBaseChooser.getBase(Globals.getSettings().getDisplayValuesInHex());
        String addrStr = NumberDisplayBaseChooser.formatUnsignedInteger(addr, base);

        String segment = "data";
        int offsetRows = 0;
        final long chunkSize = (long) DATA_ROWS_DEFAULT * DATA_BYTES_PER_ROW;
        if (addr >= 0) {
            long segmentBase;
            if (Memory.inKernelDataSegment(addr)) {
                segment = "kdata";
                segmentBase = Memory.kernelDataBaseAddress;
            } else if (Memory.inMemoryMapSegment(addr)) {
                segment = "mmio";
                segmentBase = Memory.memoryMapBaseAddress;
            } else if (Memory.inTextSegment(addr)) {
                segment = "text";
                segmentBase = Memory.textBaseAddress;
            } else if (addr > Memory.stackLimitAddress && addr <= Memory.stackBaseAddress) {
                segment = "stack";
                long sp = RegisterFile64.getValue(RegisterFile64.STACK_POINTER_REGISTER);
                segmentBase = sp - (sp % chunkSize);
            } else {
                long dExtern = addr - Memory.externBaseAddress;
                long dData = addr - Memory.dataBaseAddress;
                long dHeap = addr - Memory.heapBaseAddress;
                long sp = RegisterFile64.getValue(RegisterFile64.STACK_POINTER_REGISTER);
                long dStack = Math.abs(addr - sp);
                long minDist = Long.MAX_VALUE;
                if (dExtern >= 0 && dExtern < minDist) { minDist = dExtern; segment = "extern"; }
                if (dData >= 0 && dData < minDist)     { minDist = dData;   segment = "data"; }
                if (dHeap >= 0 && dHeap < minDist)    { minDist = dHeap;   segment = "heap"; }
                if (dStack < minDist)                 { segment = "stack"; }
                switch (segment) {
                    case "extern": segmentBase = Memory.externBaseAddress; break;
                    case "data":   segmentBase = Memory.dataBaseAddress; break;
                    case "heap":   segmentBase = Memory.heapBaseAddress; break;
                    case "stack":
                        sp = RegisterFile64.getValue(RegisterFile64.STACK_POINTER_REGISTER);
                        segmentBase = sp - (sp % chunkSize);
                        break;
                    default:       segmentBase = Memory.dataBaseAddress; break;
                }
            }
            long byteOffset = addr - segmentBase;
            if (byteOffset < 0) byteOffset = 0;
            offsetRows = (int) (byteOffset / chunkSize);
            if (offsetRows < 0) offsetRows = 0;
        }

        String access = (GuiHighlightMirror.lastMemoryAccessType == AccessNotice.WRITE) ? "write" : "read";
        return "{\"addressRaw\":" + addr + ",\"address\":\"" + ApiServer.escapeJson(addrStr) + "\",\"length\":" + len
                + ",\"segment\":\"" + ApiServer.escapeJson(segment) + "\",\"offsetRows\":" + offsetRows
                + ",\"access\":\"" + access + "\"}";
    }

    private static String jsonSummary() {
        int valueBase = NumberDisplayBaseChooser.getBase(Globals.getSettings().getDisplayValuesInHex());
        long pc = RegisterFile64.getProgramCounterLong();
        String pcStr = NumberDisplayBaseChooser.formatUnsignedInteger(pc, valueBase);
        String lastInstr = "";
        try {
            if (Globals.memory != null && pc >= 4) {
                ProgramStatement st = Globals.memory.getStatementNoNotify((int) (pc - 4));
                if (st != null) {
                    lastInstr = st.getPrintableBasicAssemblyStatement();
                }
            }
        } catch (Exception ignored) {
        }
        int menuState = VenusUI.getMenuState();
        String runState = (menuState == FileStatus.RUNNING) ? "running" : "paused";
        return "{\"pc\":\"" + ApiServer.escapeJson(pcStr) + "\",\"pcRaw\":" + pc
                + ",\"lastInstruction\":\"" + ApiServer.escapeJson(lastInstr)
                + "\",\"stepsExecuted\":0,\"runState\":\"" + runState + "\"}";
    }

    private static String jsonText() {
        long highlightPc = RegisterFile64.getProgramCounterLong();
        boolean inDelay = Simulator.inDelaySlot();
        if (Globals.program == null) {
            return "{\"rows\":[],\"highlightPc\":null,\"inDelaySlot\":" + inDelay + "}";
        }
        int addressBase = Globals.getGui() != null
                ? Globals.getGui().getMainPane().getExecutePane().getAddressDisplayBase()
                : NumberDisplayBaseChooser.getBase(true);

        List<String> rows = new ArrayList<>();
        java.util.Map<Long, Boolean> bpMap = new java.util.LinkedHashMap<>();
        try {
            if (Globals.getGui() != null) {
                for (long[] pair : Globals.getGui().getMainPane().getExecutePane()
                        .getTextSegmentWindow().getBreakpointStatusList()) {
                    bpMap.put(pair[0], pair[1] == 1);
                }
            }
        } catch (Exception ignored) {}
        boolean usedMachineList = false;
        try {
            @SuppressWarnings("unchecked")
            List<ProgramStatement> list = Globals.program.getMachineList();
            if (list != null && !list.isEmpty()) {
                for (ProgramStatement st : list) {
                    if (st == null) {
                        continue;
                    }
                    long addr = st.getAddress();
                    String addrStr = NumberDisplayBaseChooser.formatUnsignedInteger(addr, addressBase);
                    String codeStr = NumberDisplayBaseChooser.formatNumber(st.getBinaryStatement(), 16);
                    String basic = st.getPrintableBasicAssemblyStatement();
                    String source = st.getSource();
                    boolean bp = bpMap.containsKey(addr) && bpMap.get(addr);
                    rows.add("{\"address\":\"" + ApiServer.escapeJson(addrStr) + "\",\"addr\":" + addr
                            + ",\"code\":\"" + ApiServer.escapeJson(codeStr) + "\",\"basic\":\"" + ApiServer.escapeJson(basic)
                            + "\",\"source\":\"" + ApiServer.escapeJson(source) + "\",\"breakpoint\":" + bp + "}");
                }
                usedMachineList = true;
            }
        } catch (Exception ignored) {
        }

        if (!usedMachineList) {
            try {
                long addr = Memory.textBaseAddress;
                long limit = Memory.textLimitAddress;
                final int step = Memory.WORD_LENGTH_BYTES;
                for (; addr >= 0 && addr < limit; addr += step) {
                    ProgramStatement st = null;
                    try {
                        st = Globals.memory.getStatementNoNotify((int) addr);
                    } catch (Exception ignored) {
                    }
                    if (st == null) {
                        continue;
                    }
                    String addrStr = NumberDisplayBaseChooser.formatUnsignedInteger(addr, addressBase);
                    String codeStr = NumberDisplayBaseChooser.formatNumber(st.getBinaryStatement(), 16);
                    String basic = st.getPrintableBasicAssemblyStatement();
                    String source = st.getSource();
                    boolean bp = bpMap.containsKey(addr) && bpMap.get(addr);
                    rows.add("{\"address\":\"" + ApiServer.escapeJson(addrStr) + "\",\"addr\":" + addr
                            + ",\"code\":\"" + ApiServer.escapeJson(codeStr) + "\",\"basic\":\"" + ApiServer.escapeJson(basic)
                            + "\",\"source\":\"" + ApiServer.escapeJson(source) + "\",\"breakpoint\":" + bp + "}");
                }
            } catch (Exception ignored) {
            }
        }

        return "{\"rows\":[" + String.join(",", rows) + "],\"highlightPc\":" + highlightPc
                + ",\"inDelaySlot\":" + inDelay + "}";
    }

    /**
     * 与快照中 {@code "labels":...} 完全一致的 JSON 文档，供 {@code GET /api/execute/labels} 使用（PRD FR-12）。
     */
    public static String buildExecuteLabelsJsonDocument() {
        return "{\"labels\":" + jsonLabels() + "}";
    }

    private static String jsonLabels() {
        int addressBase = Globals.getGui() != null
                ? Globals.getGui().getMainPane().getExecutePane().getAddressDisplayBase()
                : NumberDisplayBaseChooser.getBase(true);
        List<String> entries = new ArrayList<>();
        java.util.function.BiConsumer<SymbolTable, String> addSymbols = (symtab, tableName) -> {
            if (symtab == null) {
                return;
            }
            List<Symbol> all = symtab.getAllSymbols();
            for (Symbol s : all) {
                if (s == null) {
                    continue;
                }
                long addr = s.getAddress();
                String addrStr = NumberDisplayBaseChooser.formatNumber(addr, addressBase);
                entries.add("{\"name\":\"" + ApiServer.escapeJson(s.getName()) + "\",\"address\":\""
                        + ApiServer.escapeJson(addrStr) + "\",\"table\":\"" + ApiServer.escapeJson(tableName) + "\"}");
            }
        };
        addSymbols.accept(Globals.symbolTable, "(global)");
        // Web 多会话：局部符号表必须来自本会话在汇编成功时固化的列表，禁止读可能被其他会话覆盖的静态表
        List<LoongArchprogram> progs;
        WebExecutionSession sess = WebSessionManager.getMountedWebSessionOrNull();
        if (sess != null) {
            progs = sess.getAssembledProgramsForLabelsSnapshot();
        } else {
            @SuppressWarnings("unchecked")
            List<LoongArchprogram> fromSwing = RunAssembleAction.getLoongArchprogramsToAssemble();
            progs = (fromSwing != null) ? fromSwing : Collections.emptyList();
        }
        for (LoongArchprogram p : progs) {
            if (p == null) {
                continue;
            }
            SymbolTable st = p.getLocalSymbolTable();
            String name = p.getFilename() != null ? new java.io.File(p.getFilename()).getName() : "(local)";
            addSymbols.accept(st, name);
        }
        return "[" + String.join(",", entries) + "]";
    }

    /**
     * 与 {@link lars.venus.DataSegmentWindow#updateModelForMemoryRange} 一致：默认关闭自修改代码时，
     * {@link Memory#getWordNoNotify} 对用户/内核 .text 会抛异常，GUI 会临时打开非持久化选项再读；
     * 此处用 {@link Memory#getStatementNoNotify} 取指令编码，避免 Web 快照整格为 0。
     */
    public static int wordValueForExecuteDataView(long wordAddr) {
        try {
            if (Memory.inTextSegment(wordAddr) || Memory.inKernelTextSegment(wordAddr)) {
                ProgramStatement st = Globals.memory.getStatementNoNotify(wordAddr);
                return st == null ? 0 : st.getBinaryStatement();
            }
            return Globals.memory.getWordNoNotify(wordAddr);
        } catch (Exception e) {
            return 0;
        }
    }

    private static String jsonDataAndDiff(String segment, int offsetRows, int rowsCount) {
        long highlightAddr = GuiHighlightMirror.lastMemoryAccessAddress;
        int valueBase = NumberDisplayBaseChooser.getBase(Globals.getSettings().getDisplayValuesInHex());
        String memAccess = (GuiHighlightMirror.lastMemoryAccessType == AccessNotice.WRITE) ? "write" : "read";

        if (Globals.memory == null) {
            return "{\"segment\":\"" + ApiServer.escapeJson(segment) + "\",\"offsetRows\":" + offsetRows
                    + ",\"rows\":[],\"highlightAddress\":-1,\"memoryAccess\":\"read\",\"changedCells\":{}}";
        }

        long base = dataSegmentBase(segment, rowsCount);
        base = base + (long) offsetRows * DATA_BYTES_PER_ROW;

        List<String> rowJson = new ArrayList<>();

        for (int r = 0; r < rowsCount; r++) {
            long rowAddr = base + (long) r * DATA_BYTES_PER_ROW;
            String addrStr = NumberDisplayBaseChooser.formatUnsignedInteger(rowAddr, valueBase);
            List<String> cells = new ArrayList<>();
            for (int i = 0; i < DATA_BYTES_PER_ROW; i += 4) {
                long wordAddr = rowAddr + i;
                int word = wordValueForExecuteDataView(wordAddr);
                String value = NumberDisplayBaseChooser.formatNumber(word, valueBase);
                cells.add("\"" + ApiServer.escapeJson(value) + "\"");
            }
            rowJson.add("{\"address\":\"" + ApiServer.escapeJson(addrStr) + "\",\"values\":["
                    + String.join(",", cells) + "]}");
        }

        int hl = highlightAddr >= 0 ? (int) highlightAddr : -1;
        return "{\"segment\":\"" + ApiServer.escapeJson(segment) + "\",\"offsetRows\":" + offsetRows
                + ",\"rows\":[" + String.join(",", rowJson) + "],\"highlightAddress\":" + hl
                + ",\"memoryAccess\":\"" + memAccess + "\",\"changedCells\":{}}";
    }

    private static long dataSegmentBase(String segment, int rowsCount) {
        switch (segment) {
            case "extern":
                return Memory.externBaseAddress;
            case "heap":
                return Memory.heapBaseAddress;
            case "stack": {
                long sp = RegisterFile64.getValue(RegisterFile64.STACK_POINTER_REGISTER);
                long chunkSize = (long) rowsCount * DATA_BYTES_PER_ROW;
                return sp - (sp % chunkSize);
            }
            case "text":
                return Memory.textBaseAddress;
            case "kdata":
                return Memory.kernelDataBaseAddress;
            case "mmio":
                return Memory.memoryMapBaseAddress;
            case "data":
            default:
                return Memory.dataBaseAddress;
        }
    }

    private static String jsonRegistersAndDiff() {
        int valueBase = NumberDisplayBaseChooser.getBase(Globals.getSettings().getDisplayValuesInHex());

        List<String> intEntries = new ArrayList<>();
        Register64[] regs = RegisterFile64.getRegisters();
        for (int i = 0; i < RegisterFile64.REGISTER_NUM; i++) {
            String name = regs[i].getName();
            String value = NumberDisplayBaseChooser.formatNumber(regs[i].getValue(), valueBase);
            intEntries.add("{\"name\":\"" + ApiServer.escapeJson(name) + "\",\"number\":" + i
                    + ",\"value\":\"" + ApiServer.escapeJson(value) + "\"}");
        }
        String pcValue = NumberDisplayBaseChooser.formatUnsignedInteger(RegisterFile64.getProgramCounter(), valueBase);
        intEntries.add("{\"name\":\"pc\",\"number\":32,\"value\":\"" + ApiServer.escapeJson(pcValue) + "\"}");

        String schValue = NumberDisplayBaseChooser.formatNumber(RegisterFile64.getStableCounterHighRegister().getValue(), valueBase);
        intEntries.add("{\"name\":\"StableCountHigh\",\"number\":35,\"value\":\"" + ApiServer.escapeJson(schValue) + "\"}");

        String sclValue = NumberDisplayBaseChooser.formatNumber(RegisterFile64.getStableCounterLowRegister().getValue(), valueBase);
        intEntries.add("{\"name\":\"StableCountLow\",\"number\":36,\"value\":\"" + ApiServer.escapeJson(sclValue) + "\"}");

        List<String> floatEntries = new ArrayList<>();
        FloatingRegister[] fregs = Coprocessor1.getRegisters();
        for (int i = 0; i < fregs.length; i++) {
            String name = fregs[i].getName();
            long raw = fregs[i].getValue();
            String value = NumberDisplayBaseChooser.formatDoubleNumber(raw, valueBase);
            String hexValue = "0x" + String.format("%08X", (int) raw);
            floatEntries.add("{\"name\":\"" + ApiServer.escapeJson(name) + "\",\"number\":" + fregs[i].getNumber()
                    + ",\"value\":\"" + ApiServer.escapeJson(value) + "\",\"hexValue\":\"" + hexValue + "\"}");
        }

        List<String> ctrlEntries = new ArrayList<>();
        Register64[] cregs = Coprocessor0.getRegisters();
        for (Register64 r : cregs) {
            if (r == null) {
                continue;
            }
            String name = r.getName();
            String value = NumberDisplayBaseChooser.formatNumber(r.getValue(), valueBase);
            ctrlEntries.add("{\"name\":\"" + ApiServer.escapeJson(name) + "\",\"number\":" + r.getNumber()
                    + ",\"value\":\"" + ApiServer.escapeJson(value) + "\"}");
        }

        String activeTab = GuiHighlightMirror.lastRegisterTab;
        if (activeTab == null || activeTab.isEmpty()) {
            activeTab = "int";
        }
        String hk = GuiHighlightMirror.lastRegisterKey != null ? GuiHighlightMirror.lastRegisterKey : "";

        return "{\"int\":{\"registers\":[" + String.join(",", intEntries) + "]}"
                + ",\"float\":{\"registers\":[" + String.join(",", floatEntries) + "]}"
                + ",\"control\":{\"registers\":[" + String.join(",", ctrlEntries) + "]}"
                + ",\"activeTab\":\"" + activeTab + "\",\"highlightKey\":\"" + ApiServer.escapeJson(hk) + "\"}";
    }

    private static String jsonLarsMessages() {
        String messages = "";
        try {
            WebExecutionSession sess = WebSessionManager.getMountedWebSessionOrNull();
            if (sess != null) {
                messages = sess.getMessageBuffers().getLarsText();
            } else if (Globals.getGui() != null) {
                var messagesPane = Globals.getGui().getMessagesPane();
                if (messagesPane != null) {
                    var textArea = messagesPane.getAssembleTextArea();
                    if (textArea != null) {
                        messages = textArea.getText();
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return "\"" + ApiServer.escapeJson(messages) + "\"";
    }

    private static String jsonRunIo() {
        String output = "";
        try {
            WebExecutionSession sess = WebSessionManager.getMountedWebSessionOrNull();
            if (sess != null) {
                output = sess.getMessageBuffers().getRunText();
            } else if (Globals.getGui() != null) {
                var messagesPane = Globals.getGui().getMessagesPane();
                if (messagesPane != null) {
                    var textArea = messagesPane.getRunTextArea();
                    if (textArea != null) {
                        output = textArea.getText();
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return "\"" + ApiServer.escapeJson(output) + "\"";
    }
}
