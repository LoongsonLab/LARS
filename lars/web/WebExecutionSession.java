package lars.web;

import lars.Globals;
import lars.GuiHighlightMirror;
import lars.LoongArchprogram;
import lars.assembler.SymbolTable;
import lars.loongarch.hardware.Coprocessor0;
import lars.loongarch.hardware.Coprocessor1;
import lars.loongarch.hardware.FloatingRegister;
import lars.loongarch.hardware.Memory;
import lars.loongarch.hardware.Register64;
import lars.loongarch.hardware.RegisterFile64;
import lars.venus.FileStatus;

import javax.swing.*;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 绑定到匿名 Cookie 的一条 Web 执行会话：独占 {@link Memory} 实例，
 * 并在挂起时把仍存放在静态硬件类中的状态（GPR、协处理器、FileStatus 等）快照到本对象。
 * <p>
 * 与 PRD「每用户逻辑隔离」一致：会话之间不共享可变内存镜像；同一 JVM 内仍通过
 * {@link WebSessionManager#GLOBAL_WEB_SIM_LOCK} 串行进入模拟器，避免静态寄存器交错。
 * <p>
 * 另将 {@link GuiHighlightMirror}、{@link GuiDataSegmentViewMirror} 的进程级静态镜像按会话捕获/恢复，
 * 满足 PRD §4.2 对「瞬时高亮态」与数据段导航视图态的隔离要求。
 * <p>
 * {@link WebSessionMessageBuffers} 承载 PRD 所述 Lars Messages 与 Run I/O 文本流，与全局 JTextArea 分离。
 */
public final class WebExecutionSession {

    final String token;
    private volatile long lastAccessMillis;

    private final Memory sessionMemory;
    private LoongArchprogram program;
    private SymbolTable symbolTable;

    /**
     * PRD FR-12：本会话最后一次<strong>成功</strong> Web 汇编时的多文件列表快照。
     * 禁止在 JSON labels 中依赖 {@link lars.venus.RunAssembleAction#getLoongArchprogramsToAssemble()} 的进程级静态表，
     * 否则用户 B 汇编会覆盖该表，导致用户 A 的轮询读到 B 的局部符号。
     */
    private volatile List<LoongArchprogram> assembledProgramsForLabels = Collections.emptyList();

    private final long[] gprPcStable = new long[35];

    /** Coprocessor0：与 {@link Coprocessor0#getRegisters()} 顺序一致 */
    private final long[] cop0Snapshot;
    /** Coprocessor1：$f0..$f31 原始字 */
    private final long[] cop1FpSnapshot = new long[32];
    private long cop1ConditionWord;

    private long memLastWriteAddress;
    private int memLastWriteLength;
    private long memLastExecutedInstructionAddress;
    private long memHeapAddress;

    private int fileStatusCode;
    private boolean fileAssembled;
    private boolean fileSaved;
    private boolean fileEdited;
    private String fileName;
    private File fileRef;
    private String logicalSourcePathDisplay;

    private boolean is64BitMode;

    /** 是否已完成首次安装时的「干净硬件」初始化并打过一次快照 */
    private boolean primed;

    /** 本会话独占的「瞬时高亮」镜像，与 {@link GuiHighlightMirror} 静态字段同步 */
    private GuiHighlightMirror.WebSessionHighlightState sessionHighlightState =
            GuiHighlightMirror.WebSessionHighlightState.clearedDefaults();
    /** 本会话独占的数据段导航（段类型 + 首行地址），与 {@link GuiDataSegmentViewMirror} 同步 */
    private GuiDataSegmentViewMirror.WebSessionDataViewState sessionDataViewState =
            GuiDataSegmentViewMirror.WebSessionDataViewState.clearedDefaults();

    /** 本会话独占的汇编消息与运行期 I/O 文本（与快照 JSON 中 larsMessages、runIo 同源） */
    private final WebSessionMessageBuffers messageBuffers = new WebSessionMessageBuffers();

    /** PRD FR-10：本会话独占的 BHT/Cache 等辅助工具实例，与进程级单例解耦 */
    private final WebExecutionSessionTools webTools = new WebExecutionSessionTools();

    WebExecutionSession(String token) {
        this.token = token;
        touch();
        this.sessionMemory = Memory.allocateForWebExecutionSession();
        this.sessionMemory.clear();
        Register64[] c0 = Coprocessor0.getRegisters();
        this.cop0Snapshot = new long[c0.length];
        this.program = null;
        this.symbolTable = new SymbolTable("global");
    }

    /** 供 {@link WebSessionManager} 绑定到 {@link WebSessionMessageBridge} */
    WebSessionMessageBuffers getMessageBuffers() {
        return messageBuffers;
    }

    /**
     * 在 Web 汇编成功路径末尾调用：将当前静态表或兜底单文件列表复制到本会话（浅拷贝列表，元素与 Globals 一致）。
     */
    void setAssembledProgramsForLabelsSnapshot(List<LoongArchprogram> programs) {
        if (programs == null || programs.isEmpty()) {
            assembledProgramsForLabels = Collections.emptyList();
        } else {
            assembledProgramsForLabels = Collections.unmodifiableList(new ArrayList<>(programs));
        }
    }

    /**
     * @return 可为空列表；永不为 null。未成功汇编过时为空列表（仅全局符号表可能仍有条目）。
     */
    List<LoongArchprogram> getAssembledProgramsForLabelsSnapshot() {
        return assembledProgramsForLabels;
    }

    /** 供 {@link ApiServer} 在 {@code withWebExecutionSession} 内访问本会话工具门面 */
    public WebExecutionSessionTools getWebTools() {
        return webTools;
    }

    void touch() {
        lastAccessMillis = System.currentTimeMillis();
    }

    long getLastAccessMillis() {
        return lastAccessMillis;
    }

    boolean isIdleBeyond(long idleMs) {
        return System.currentTimeMillis() - lastAccessMillis > idleMs;
    }

    private void captureCoprocessorsFromHardware() {
        Register64[] c0 = Coprocessor0.getRegisters();
        for (int i = 0; i < c0.length; i++) {
            cop0Snapshot[i] = c0[i].getValue();
        }
        for (int i = 0; i < 32; i++) {
            cop1FpSnapshot[i] = Coprocessor1.getValue(i);
        }
        cop1ConditionWord = Coprocessor1.getConditionFlags();
    }

    private void applyCoprocessorsToHardware() {
        Register64[] c0 = Coprocessor0.getRegisters();
        for (int i = 0; i < c0.length && i < cop0Snapshot.length; i++) {
            c0[i].setValueNoNotify(cop0Snapshot[i]);
        }
        FloatingRegister[] f1 = Coprocessor1.getRegisters();
        for (int i = 0; i < 32 && i < f1.length; i++) {
            f1[i].setValue(cop1FpSnapshot[i]);
        }
        Coprocessor1.webRestoreConditionWord(cop1ConditionWord);
    }

    private void captureFileStatusFromHardware() {
        fileStatusCode = FileStatus.get();
        fileAssembled = FileStatus.isAssembled();
        fileSaved = FileStatus.isSaved();
        fileEdited = FileStatus.isEdited();
        fileName = FileStatus.getName();
        fileRef = FileStatus.getFile();
        logicalSourcePathDisplay = FileStatus.getLogicalSourcePathForDisplay();
    }

    private void applyFileStatusToHardwareOnEdt() {
        Runnable r = () -> {
            FileStatus.setAssembled(fileAssembled);
            FileStatus.setSaved(fileSaved);
            FileStatus.setEdited(fileEdited);
            if (fileName != null) {
                FileStatus.setName(fileName);
            }
            FileStatus.setFile(fileRef);
            FileStatus.setLogicalSourcePathForDisplay(logicalSourcePathDisplay);
            FileStatus.set(fileStatusCode);
        };
        if (SwingUtilities.isEventDispatchThread()) {
            r.run();
        } else {
            try {
                SwingUtilities.invokeAndWait(r);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }
    }

    /**
     * 将本会话状态安装到进程内静态模拟器（Globals / 寄存器 / 协处理器 / FileStatus）。
     */
    void installIntoGlobals() {
        Memory.setWebSessionMemoryOverride(sessionMemory);
        Globals.memory = Memory.getInstance();
        Globals.program = program;
        Globals.symbolTable = symbolTable;
        Globals.set64BitMode(is64BitMode);

        if (!primed) {
            RegisterFile64.resetRegisters();
            Coprocessor0.resetRegisters();
            Coprocessor1.resetRegisters();
            Memory.lastWriteAddress = -1;
            Memory.lastWriteLength = 0;
            Memory.lastExecutedInstructionAddress = -1;
            Memory.heapAddress = Memory.heapBaseAddress;
            try {
                SwingUtilities.invokeAndWait(() -> {
                    FileStatus.reset();
                    FileStatus.set(FileStatus.NO_FILE);
                });
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
            // 新会话首装：清空全局高亮/数据段视图镜像再捕获，避免继承其他 Web 会话或桌面临时态
            GuiHighlightMirror.clear();
            GuiDataSegmentViewMirror.clear();
            primed = true;
            captureFromGlobals();
            return;
        }

        RegisterFile64.webImportScalarCpu(gprPcStable);
        Memory.lastWriteAddress = memLastWriteAddress;
        Memory.lastWriteLength = memLastWriteLength;
        Memory.lastExecutedInstructionAddress = memLastExecutedInstructionAddress;
        Memory.heapAddress = memHeapAddress;
        applyCoprocessorsToHardware();
        applyFileStatusToHardwareOnEdt();
        // 须在寄存器/内存写回之后再恢复高亮与数据段视图锚点，保证 JSON 组装读到本会话语义
        sessionHighlightState.applyToStatics();
        sessionDataViewState.applyToStatics();
    }

    /**
     * 从静态模拟器捕获当前状态写回本会话对象（供切换到其他用户前调用）。
     */
    void captureFromGlobals() {
        program = Globals.program;
        symbolTable = Globals.symbolTable;
        is64BitMode = Globals.is64BitMode();
        RegisterFile64.webExportScalarCpu(gprPcStable);
        memLastWriteAddress = Memory.lastWriteAddress;
        memLastWriteLength = Memory.lastWriteLength;
        memLastExecutedInstructionAddress = Memory.lastExecutedInstructionAddress;
        memHeapAddress = Memory.heapAddress;
        captureCoprocessorsFromHardware();
        captureFileStatusFromHardware();
        sessionHighlightState = GuiHighlightMirror.WebSessionHighlightState.captureFromStatics();
        sessionDataViewState = GuiDataSegmentViewMirror.WebSessionDataViewState.captureFromStatics();
    }

    /**
     * 卸载 Web 会话内存覆盖，使 {@link Memory#getInstance()} 回到桌面单例。
     */
    static void clearMemoryOverrideAndGlobalsPointer() {
        Memory.setWebSessionMemoryOverride(null);
        Globals.memory = Memory.getInstance();
    }
}
