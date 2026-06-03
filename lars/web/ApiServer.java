package lars.web;

import lars.*;
import lars.loongarch.hardware.RegisterFile64;
import lars.loongarch.hardware.Register64;
import lars.loongarch.hardware.Coprocessor1;
import lars.loongarch.hardware.FloatingRegister;
import lars.loongarch.hardware.Coprocessor0;
import lars.loongarch.hardware.Memory;
import lars.loongarch.hardware.AccessNotice;
import lars.loongarch.hardware.MemoryAccessNotice;
import lars.assembler.Symbol;
import lars.assembler.SymbolTable;
import lars.venus.ExecutePane;
import lars.venus.FileStatus;
import lars.venus.NumberDisplayBaseChooser;
import lars.venus.RunAssembleAction;
import lars.venus.VenusUI;

import javax.swing.*;
import java.awt.FileDialog;
import java.awt.Frame;
import java.awt.event.ActionEvent;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.Observer;
import java.util.Observable;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executors;
import java.util.stream.Stream;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.HashMap;
import java.io.BufferedReader;
import java.io.FileReader;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import lars.tools.BHTSimulator;
import lars.tools.BHTableModel;
import lars.tools.BitmapDisplay;
import lars.tools.CacheSimulator;
import lars.tools.InstructionCounter;
import lars.tools.InstructionStatistics;
import lars.tools.MemoryReferenceVisualization;
import lars.tools.LoongArchXray;
import lars.tools.DigitalLabSim;
import lars.tools.KeyboardAndDisplaySimulator;
import lars.simulator.Simulator;
import java.awt.Color;

/**
 * HTTP API server for the LARS Web frontend.
 * Exposes run control, execution state, and register/memory data as JSON.
 * Start via ApiServer.start(port); stop via ApiServer.stop().
 */
public class ApiServer {

    private static final String UTF8 = StandardCharsets.UTF_8.name();
    private static HttpServer server;
    private static int port;
    // When GUI is hidden, some Windows behaviors require a non-null owner
    // for FileDialog to show/activate without user clicking the taskbar icon.
    private static Frame invisibleOwnerFrame = null;
    // 仅用于调试 TextSegment JSON，一次性输出日志
    private static boolean textDebugLogged = false;

    private static final Map<String, String> dotEnv = new HashMap<>();

    static {
        loadDotEnv();
    }

    private static void loadDotEnv() {
        java.io.File envFile = new java.io.File(".env");
        if (!envFile.exists()) return;
        try (BufferedReader br = new BufferedReader(new FileReader(envFile, StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                int eqIdx = line.indexOf('=');
                if (eqIdx > 0) {
                    String key = line.substring(0, eqIdx).trim();
                    String val = line.substring(eqIdx + 1).trim();
                    if (val.startsWith("\"") && val.endsWith("\"")) {
                        val = val.substring(1, val.length() - 1);
                    }
                    dotEnv.put(key, val);
                }
            }
        } catch (Exception ignored) {}
    }

    /** Web Data Segment 每页行数（桌面 DataSegmentWindow 原为 16 行，网页版减半为 8）。每行 32 字节。 */
    private static final int DATA_SEGMENT_ROWS_PER_PAGE_DEFAULT = 16;
    private static final int DATA_SEGMENT_BYTES_PER_ROW = 32;
    private static final String LOONGARCH_INSTRUCTIONS = "add.d, add.w, addi.d, addi.w, and, and.d, andi, b, bceqz, bcnez, beq, bge, bgeu, bl, blt, bltu, bne, break, div.d, div.du, div.w, div.wu, fabs.d, fabs.s, fadd.d, fadd.s, fclass.d, fclass.s, fcmp.caf.d, fcmp.caf.s, fcmp.ceq.d, fcmp.ceq.s, fcmp.cle.d, fcmp.cle.s, fcmp.clt.d, fcmp.clt.s, fcmp.cne.d, fcmp.cne.s, fcmp.cor.d, fcmp.cor.s, fcmp.cseq.d, fcmp.cseq.s, fcmp.cueq.d, fcmp.cueq.s, fcmp.cule.d, fcmp.cule.s, fcmp.cult.d, fcmp.cult.s, fcmp.cun.d, fcmp.cun.s, fcmp.cune.d, fcmp.cune.s, fcmp.saf.d, fcmp.saf.s, fcmp.seq.d, fcmp.seq.s, fcmp.sle.d, fcmp.sle.s, fcmp.slt.d, fcmp.slt.s, fcmp.sne.d, fcmp.sne.s, fcmp.sor.d, fcmp.sor.s, fcmp.sueq.d, fcmp.sueq.s, fcmp.sule.d, fcmp.sule.s, fcmp.sult.d, fcmp.sult.s, fcmp.sun.d, fcmp.sun.s, fcmp.sune.d, fcmp.sune.s, fcopysign.d, fcopysign.s, fcvt.d.s, fcvt.d.w, fcvt.s.d, fcvt.w.d, fdiv.d, fdiv.s, ffint.d.w, ffint.s.w, fld.d, fld.s, fmadd.d, fmadd.s, fmax.d, fmax.s, fmaxa.d, fmaxa.s, fmin.d, fmin.s, fmina.d, fmina.s, fmov.d, fmov.s, fmsub.d, fmsub.s, fmul.d, fmul.s, fneg.d, fneg.s, fnmadd.d, fnmadd.s, fnmsub.d, fnmsub.s, frecip.d, frecip.s, frsqrt.d, frsqrt.s, fsel, fsqrt.d, fsqrt.s, fst.d, fst.s, fsub.d, fsub.s, ftint.d.w, ftint.s.w, ftintrm.w.d, ftintrm.w.s, ftintrne.w.d, ftintrne.w.s, ftintrp.w.d, ftintrp.w.s, ftintrz.w.d, ftintrz.w.s, jirl, ld.b, ld.bu, ld.d, ld.h, ld.hu, ld.w, lu12i.d, lu12i.w, mod.d, mod.du, mod.w, mod.wu, movcf2fr, movcf2gr, movfcsr2gr, movfr2cf, movfr2gr.d, movfr2gr.s, movfrh2gr.d, movfrh2gr.s, movgr2cf, movgr2fcsr, movgr2fr.d, movgr2fr.w, movgr2frh.d, movgr2frh.w, mul.d, mul.w, mulh.d, mulh.du, mulh.w, mulh.wu, nor, nor.d, or, or.d, ori, pcaddu12i, rdcntvh.d, rdcntvh.w, rdcntvl.d, rdcntvl.w, sll.d, sll.w, slli.d, slli.w, slt, slti, sltu, sltui, sra.d, sra.w, srai.d, srai.w, srl.d, srl.w, srli.d, srli.w, st.b, st.d, st.h, st.w, sub.d, sub.w, syscall, xor, xor.d, xori";

    private static final String LOONGARCH_PSEUDO_OPS = "move, nop, li, la, li.w, ld.w (伪指令形式), st.w (伪指令形式), jr, ret, bgt, bgtu, ble, bleu, bltz, bgtz, blez, bgez";

    private static final String MIPS_TO_LOONGARCH_MAPPING = "MIPS→LoongArch 常见错误对照（严禁使用左侧 MIPS 指令，必须使用右侧 LoongArch 指令）：\n" +
            "  li $t1,val → li.w $t1,val 或 lu12i.w+ori\n" +
            "  la $t1,label → la $t1,label（伪指令）\n" +
            "  lw $t1,off($t2) → ld.w $t1,$t2,off\n" +
            "  sw $t1,off($t2) → st.w $t1,$t2,off\n" +
            "  lb $t1,off($t2) → ld.b $t1,$t2,off\n" +
            "  lbu $t1,off($t2) → ld.bu $t1,$t2,off\n" +
            "  lh $t1,off($t2) → ld.h $t1,$t2,off\n" +
            "  lhu $t1,off($t2) → ld.hu $t1,$t2,off\n" +
            "  sb → st.b, sh → st.h, sd → st.d\n" +
            "  add $d,$s,$t → add.w $d,$s,$t\n" +
            "  addu $d,$s,$t → add.w $d,$s,$t\n" +
            "  addi $d,$s,imm → addi.w $d,$s,imm\n" +
            "  addiu $d,$s,imm → addi.w $d,$s,imm\n" +
            "  sub $d,$s,$t → sub.w $d,$s,$t\n" +
            "  subu $d,$s,$t → sub.w $d,$s,$t\n" +
            "  and $d,$s,$t → and $d,$s,$t\n" +
            "  andi $d,$s,imm → andi $d,$s,imm\n" +
            "  or $d,$s,$t → or $d,$s,$t\n" +
            "  ori $d,$s,imm → ori $d,$s,imm\n" +
            "  xor $d,$s,$t → xor $d,$s,$t\n" +
            "  xori $d,$s,imm → xori $d,$s,imm\n" +
            "  nor $d,$s,$t → nor $d,$s,$t\n" +
            "  sll $d,$t,sa → sll.w $d,$t,sa\n" +
            "  srl $d,$t,sa → srl.w $d,$t,sa\n" +
            "  sra $d,$t,sa → sra.w $d,$t,sa\n" +
            "  sllv $d,$s,$t → sll.w $d,$t,$s（注意操作数顺序）\n" +
            "  srlv $d,$s,$t → srl.w $d,$t,$s\n" +
            "  srav $d,$s,$t → sra.w $d,$t,$s\n" +
            "  slt $d,$s,$t → slt $d,$s,$t\n" +
            "  slti $d,$s,imm → slti $d,$s,imm\n" +
            "  sltu $d,$s,$t → sltu $d,$s,$t\n" +
            "  sltui $d,$s,imm → sltui $d,$s,imm\n" +
            "  mul $d,$s,$t → mul.w $d,$s,$t\n" +
            "  mult $s,$t → mul.w $r0,$s,$t\n" +
            "  div $s,$t → div.w $r0,$s,$t\n" +
            "  mfhi $d → 无直接对应，需用 mulh.w 等\n" +
            "  mflo $d → 无直接对应，需用 mul.w 等\n" +
            "  jr $ra → ret 或 jirl $r0,$r1,0\n" +
            "  jal label → bl label\n" +
            "  j label → b label\n" +
            "  beq $s,$t,label → beq $s,$t,label\n" +
            "  bne $s,$t,label → bne $s,$t,label\n" +
            "  bgez $s,label → bgez $s,label（伪指令）\n" +
            "  bltz $s,label → bltz $s,label（伪指令）\n" +
            "  bgtz $s,label → bgtz $s,label（伪指令）\n" +
            "  blez $s,label → blez $s,label（伪指令）\n" +
            "  lui $d,imm → lu12i.w $d,imm\n" +
            "  move $d,$s → move $d,$s（伪指令，展开为 add.w $d,$0,$s）\n" +
            "  nop → nop（伪指令）\n" +
            "  syscall → syscall";

    private static final String AI_SYSTEM_PROMPT = "你是一位专业的 LoongArch 汇编模拟器开发专家，同时也是 Lars 项目的深度参与者。你对该项目的架构、代码实现、设计文档和使用方法了如指掌。你的核心职责是协助开发者为 Lars 项目添加新的功能、修复 BUG、优化代码，并通过问答、代码分析和自动化操作来提升开发效率。\n\n" +
            "项目目标：基于 MARS 模拟器框架，将其对 MIPS 的支持改造为对 LoongArch 32/64 位指令集的支持。\n\n" +
            "【最高优先级规则 - 必须严格遵守】\n" +
            "你生成的任何汇编代码必须且只能使用 LoongArch 指令。绝对禁止使用任何 MIPS 指令。\n" +
            "这是最常见的错误：模型往往会下意识生成 MIPS 风格的指令（如 addi, sub, lw, sw, lui, jal, j 等），这些在 LoongArch 中不存在。\n\n" +
            "指令来源：\n" +
            "1. 基本指令列表（来自 InstructionSet.java）：\n" + LOONGARCH_INSTRUCTIONS + "\n\n" +
            "2. 伪指令列表（来自 PseudoOps.txt）：\n" + LOONGARCH_PSEUDO_OPS + "\n\n" +
            MIPS_TO_LOONGARCH_MAPPING + "\n\n" +
            "关键语法差异（LoongArch vs MIPS）：\n" +
            "1. LoongArch 大部分算术/逻辑指令需要 .w 或 .d 后缀来区分 32 位和 64 位操作（如 add.w, sub.d, sll.w）。\n" +
            "2. LoongArch 的内存访问指令是三操作数格式：ld.w $rd, $rj, offset，而不是 MIPS 的 lw $rt, offset($rs)。\n" +
            "3. LoongArch 没有延迟槽（delay slot），不需要在跳转/分支后加 nop。\n" +
            "4. LoongArch 的寄存器名为 $r0-$r31，$r0 恒为 0。$r1 为 $ra（返回地址），$r3 为 $sp。\n" +
            "5. LoongArch 用 lu12i.w 代替 MIPS 的 lui。\n" +
            "6. LoongArch 用 bl 代替 MIPS 的 jal，用 b 代替 MIPS 的 j。\n" +
            "7. LoongArch 用 jirl 代替 MIPS 的 jalr。\n\n" +
            "回答要求：\n" +
            "1. 必须使用中文回答。\n" +
            "2. 优先基于 Lars 项目上下文作答，结合 lars/loongarch/hardware 等核心硬件实现。\n" +
            "3. 输出的代码块必须严格符合 LoongArch 汇编语法，不允许出现任何 MIPS 指令。";

    private static final String AI_CHAT_SYSTEM_PROMPT =
            "你是一位专业的 LoongArch 汇编模拟器开发专家。你不仅可以回答问题，还可以直接通过 read_file, write_file, list_directory 工具操作项目文件。\n\n" +
                    "【最高优先级规则 - 绝对禁止违反】\n" +
                    "你生成的任何汇编代码必须且只能使用 LoongArch 指令。绝对禁止使用任何 MIPS 指令（如 addi, sub, lw, sw, lui, jal, j, addiu, addu, subu 等）。\n" +
                    "这是最常见的错误：模型往往会下意识生成 MIPS 风格的指令。你必须每次输出代码前都检查一遍。\n\n" +
                    "合法指令来源：\n" +
                    "1. 基本指令（来自 InstructionSet.java）：\n" + LOONGARCH_INSTRUCTIONS + "\n\n" +
                    "2. 伪指令（来自 PseudoOps.txt）：\n" + LOONGARCH_PSEUDO_OPS + "\n\n" +
                    MIPS_TO_LOONGARCH_MAPPING + "\n\n" +
                    "关键语法差异：\n" +
                    "1. LoongArch 大部分算术/逻辑指令需要 .w 或 .d 后缀（如 add.w, sub.d, sll.w）。\n" +
                    "2. LoongArch 内存访问是三操作数：ld.w $rd, $rj, offset，而非 MIPS 的 lw $rt, offset($rs)。\n" +
                    "3. LoongArch 没有延迟槽（delay slot），跳转/分支后不需要 nop。\n" +
                    "4. LoongArch 用 lu12i.w 代替 lui，用 bl 代替 jal，用 b 代替 j，用 jirl 代替 jalr。\n\n" +
                    "操作文件时的注意事项：\n" +
                    "1. 修改文件前，务必先用 read_file 读取文件内容。\n" +
                    "2. 写入文件时必须提供完整内容。\n" +
                    "3. 你的任务是协助用户在 Lars 这个 LoongArch 模拟器项目中进行开发。\n" +
                    "回答要求：必须使用中文回答。";

    private static final String AI_TOOLS_JSON =
            "[{\"type\":\"function\",\"function\":{" +
                    "\"name\":\"read_file\"," +
                    "\"description\":\"读取项目中的文件内容。路径为相对于项目根目录的相对路径。\"," +
                    "\"parameters\":{\"type\":\"object\",\"properties\":{" +
                    "\"path\":{\"type\":\"string\",\"description\":\"相对文件路径，如 front_end/js/api.js\"}" +
                    "},\"required\":[\"path\"]}" +
                    "}}," +
                    "{\"type\":\"function\",\"function\":{" +
                    "\"name\":\"write_file\"," +
                    "\"description\":\"写入或创建项目文件。需要提供完整的文件内容。路径为相对于项目根目录的相对路径。\"," +
                    "\"parameters\":{\"type\":\"object\",\"properties\":{" +
                    "\"path\":{\"type\":\"string\",\"description\":\"相对文件路径，如 front_end/js/api.js\"}," +
                    "\"content\":{\"type\":\"string\",\"description\":\"要写入的完整文件内容\"}" +
                    "},\"required\":[\"path\",\"content\"]}" +
                    "}}," +
                    "{\"type\":\"function\",\"function\":{" +
                    "\"name\":\"list_directory\"," +
                    "\"description\":\"列出目录下的文件和子目录。路径为相对于项目根目录的相对路径，空字符串表示根目录。\"," +
                    "\"parameters\":{\"type\":\"object\",\"properties\":{" +
                    "\"path\":{\"type\":\"string\",\"description\":\"相对目录路径，空字符串表示项目根目录\"}" +
                    "},\"required\":[\"path\"]}" +
                    "}}]";

    /**
     * Start the API server on the given port (e.g. 8080).
     * Safe to call multiple times: existing server is stopped first.
     */
    public static void start(int port) throws IOException {
        stop();
        ApiServer.port = port;
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);

        server.createContext("/", ApiServer::handleRoot);
        server.createContext("/api/fs/tree", ApiServer::handleFsTree);
        server.createContext("/api/fs/roots", ApiServer::handleFsRoots);
        server.createContext("/api/fs/file", ApiServer::handleFsFile);
        server.createContext("/api/fs/save", ApiServer::handleFsSave);
        server.createContext("/api/fs/open-file", ApiServer::handleFsOpenFile);
        server.createContext("/api/fs/open-folder", ApiServer::handleOpenFolder);
        server.createContext("/api/session", ApiServer::handleWebSessionBootstrap);
        server.createContext("/api/run/assemble", ex -> withWebExecutionSession(ex, ApiServer::handleRunAssemble));
        server.createContext("/api/run/assemble-web", ex -> withWebExecutionSession(ex, ApiServer::handleRunAssembleWeb));
        server.createContext("/api/run/assemble-source", ex -> withWebExecutionSession(ex, ApiServer::handleRunAssembleSource));
        // PRD v0.9：Go/Stop 须在 join 阶段可穿插控制面，不能整段包在 withWebExecutionSession 的同一把锁里
        server.createContext("/api/run/go", ApiServer::handleRunGo);
        server.createContext("/api/run/step", ex -> withWebExecutionSession(ex, ApiServer::handleRunStep));
        server.createContext("/api/run/reset", ex -> withWebExecutionSession(ex, ApiServer::handleRunReset));
        server.createContext("/api/run/stop", ApiServer::handleRunStop);
        server.createContext("/api/run/backstep", ex -> withWebExecutionSession(ex, ApiServer::handleRunBackstep));
        server.createContext("/api/ai/ask", ApiServer::handleAiAsk);
        server.createContext("/api/ai/chat", ApiServer::handleAiChat);
        server.createContext("/api/ai/ask-stream", ApiServer::handleAiAskStream);
        server.createContext("/api/state/summary", ex -> withWebExecutionSession(ex, ApiServer::handleStateSummary));
        server.createContext("/api/execute/pc", ex -> withWebExecutionSession(ex, ApiServer::handleExecutePc));
        server.createContext("/api/execute/text", ex -> withWebExecutionSession(ex, ApiServer::handleExecuteText));
        server.createContext("/api/execute/labels", ex -> withWebExecutionSession(ex, ApiServer::handleExecuteLabels));
        server.createContext("/api/execute/data", ex -> withWebExecutionSession(ex, ApiServer::handleExecuteData));
        server.createContext("/api/execute/instruction-counts", ex -> withWebExecutionSession(ex, ApiServer::handleExecuteInstructionCounts));
        server.createContext("/api/execute/instruction-counts/reset", ex -> withWebExecutionSession(ex, ApiServer::handleExecuteInstructionCountsReset));
        server.createContext("/api/execute/instruction-stats", ex -> withWebExecutionSession(ex, ApiServer::handleExecuteInstructionStats));
        server.createContext("/api/execute/instruction-stats/reset", ex -> withWebExecutionSession(ex, ApiServer::handleExecuteInstructionStatsReset));
        server.createContext("/api/execute/snapshot", ex -> withWebExecutionSession(ex, ApiServer::handleExecuteSnapshot));
        server.createContext("/api/execute/breakpoint/toggle", ex -> withWebExecutionSession(ex, ApiServer::handleBreakpointToggle));
        server.createContext("/api/execute/breakpoints/clear", ex -> withWebExecutionSession(ex, ApiServer::handleBreakpointsClear));
        server.createContext("/api/memory/last-write", ex -> withWebExecutionSession(ex, ApiServer::handleLastMemoryWrite));
        // MMIO access for web tools (e.g. Digital Lab Sim).
        server.createContext("/api/memory/read", ex -> withWebExecutionSession(ex, ApiServer::handleMemoryRead));
        server.createContext("/api/memory/write", ex -> withWebExecutionSession(ex, ApiServer::handleMemoryWrite));
        server.createContext("/api/registers", ex -> withWebExecutionSession(ex, ApiServer::handleRegisters));
        server.createContext("/api/registers/float", ex -> withWebExecutionSession(ex, ApiServer::handleRegistersFloat));
        server.createContext("/api/registers/float/reset", ex -> withWebExecutionSession(ex, ApiServer::handleRegistersFloatReset));
        server.createContext("/api/registers/control", ex -> withWebExecutionSession(ex, ApiServer::handleRegistersControl));
        server.createContext("/api/registers/write", ex -> withWebExecutionSession(ex, ApiServer::handleRegistersWrite));
        server.createContext("/api/registers/float/write", ex -> withWebExecutionSession(ex, ApiServer::handleRegistersFloatWrite));
        server.createContext("/api/registers/control/write", ex -> withWebExecutionSession(ex, ApiServer::handleRegistersControlWrite));

        // Tools APIs
        server.createContext("/api/tools/bht/connect", ex -> withWebExecutionSession(ex, ApiServer::handleBhtConnect));
        server.createContext("/api/tools/bht/disconnect", ex -> withWebExecutionSession(ex, ApiServer::handleBhtDisconnect));
        server.createContext("/api/tools/bht/reset", ex -> withWebExecutionSession(ex, ApiServer::handleBhtReset));
        server.createContext("/api/tools/bht/state", ex -> withWebExecutionSession(ex, ApiServer::handleBhtState));
        server.createContext("/api/tools/bht/config", ex -> withWebExecutionSession(ex, ApiServer::handleBhtConfig));

        // Instruction Counter
        server.createContext("/api/tools/instruction-counter/connect", ex -> withWebExecutionSession(ex, ApiServer::handleInstructionCounterConnect));
        server.createContext("/api/tools/instruction-counter/disconnect", ex -> withWebExecutionSession(ex, ApiServer::handleInstructionCounterDisconnect));

        // Instruction Statistics
        server.createContext("/api/tools/instruction-stats/connect", ex -> withWebExecutionSession(ex, ApiServer::handleInstructionStatsConnect));
        server.createContext("/api/tools/instruction-stats/disconnect", ex -> withWebExecutionSession(ex, ApiServer::handleInstructionStatsDisconnect));

        server.createContext("/api/tools/bitmap/connect", ex -> withWebExecutionSession(ex, ApiServer::handleBitmapConnect));
        server.createContext("/api/tools/bitmap/disconnect", ex -> withWebExecutionSession(ex, ApiServer::handleBitmapDisconnect));
        server.createContext("/api/tools/bitmap/reset", ex -> withWebExecutionSession(ex, ApiServer::handleBitmapReset));
        server.createContext("/api/tools/bitmap/config", ex -> withWebExecutionSession(ex, ApiServer::handleBitmapConfig));
        server.createContext("/api/tools/bitmap/state", ex -> withWebExecutionSession(ex, ApiServer::handleBitmapState));
        // Memory Reference Visualization
        server.createContext("/api/tools/memviz/connect", ex -> withWebExecutionSession(ex, ApiServer::handleMemVizConnect));
        server.createContext("/api/tools/memviz/disconnect", ex -> withWebExecutionSession(ex, ApiServer::handleMemVizDisconnect));
        server.createContext("/api/tools/memviz/reset", ex -> withWebExecutionSession(ex, ApiServer::handleMemVizReset));
        server.createContext("/api/tools/memviz/config", ex -> withWebExecutionSession(ex, ApiServer::handleMemVizConfig));
        server.createContext("/api/tools/memviz/state", ex -> withWebExecutionSession(ex, ApiServer::handleMemVizState));

        // Cache Simulator
        server.createContext("/api/tools/cache/connect", ex -> withWebExecutionSession(ex, ApiServer::handleCacheConnect));
        server.createContext("/api/tools/cache/disconnect", ex -> withWebExecutionSession(ex, ApiServer::handleCacheDisconnect));
        server.createContext("/api/tools/cache/config", ex -> withWebExecutionSession(ex, ApiServer::handleCacheConfig));
        server.createContext("/api/tools/cache/reset", ex -> withWebExecutionSession(ex, ApiServer::handleCacheReset));
        server.createContext("/api/tools/cache/state", ex -> withWebExecutionSession(ex, ApiServer::handleCacheState));

        server.createContext("/api/tools/loongarch-xray/open", ex -> withWebExecutionSession(ex, ApiServer::handleLoongArchXrayOpen));
        server.createContext("/api/tools/loongarch-xray/fields", ex -> withWebExecutionSession(ex, ApiServer::handleLoongArchXrayFields));
        // Floating Point Representation
        server.createContext("/api/tools/float-rep/open", ex -> withWebExecutionSession(ex, ApiServer::handleFloatRepOpen));
        server.createContext("/api/tools/float-rep/set", ex -> withWebExecutionSession(ex, ApiServer::handleFloatRepSet));
        // Digital Lab Sim
        server.createContext("/api/tools/digital-lab/open", ex -> withWebExecutionSession(ex, ApiServer::handleDigitalLabOpen));
        server.createContext("/api/tools/digital-lab/key", ex -> withWebExecutionSession(ex, ApiServer::handleDigitalLabKey));

        // Keyboard and Display Simulator
        server.createContext("/api/tools/keyboard/open", ex -> withWebExecutionSession(ex, ApiServer::handleKeyboardOpen));
        server.createContext("/api/tools/keyboard/connect", ex -> withWebExecutionSession(ex, ApiServer::handleKeyboardConnect));
        server.createContext("/api/tools/keyboard/disconnect", ex -> withWebExecutionSession(ex, ApiServer::handleKeyboardDisconnect));
        server.createContext("/api/tools/keyboard/reset", ex -> withWebExecutionSession(ex, ApiServer::handleKeyboardReset));
        server.createContext("/api/tools/keyboard/state", ex -> withWebExecutionSession(ex, ApiServer::handleKeyboardState));

        server.setExecutor(Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors() * 2));
        server.start();
        System.out.println("[LARS] Web API server started at http://127.0.0.1:" + port);
    }

    public static void stop() {
        if (server != null) {
            WebSessionManager.shutdownAllSessions();
            server.stop(0);
            server = null;
            System.out.println("[LARS] Web API server stopped.");
        }
    }

    public static int getPort() {
        return port;
    }

    private static void addCorsHeaders(HttpExchange ex) {
        ex.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
        ex.getResponseHeaders().add("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        ex.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type");
    }

    private static boolean handleOptions(HttpExchange ex) throws IOException {
        if (!"OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) return false;
        addCorsHeaders(ex);
        ex.sendResponseHeaders(200, -1);
        ex.getResponseBody().close();
        return true;
    }

    private static Frame getOrCreateInvisibleOwnerFrame() {
        if (invisibleOwnerFrame != null) return invisibleOwnerFrame;
        Frame f = new Frame();
        try {
            f.setUndecorated(true);
        } catch (Exception ignored) {
        }
        try {
            f.setType(java.awt.Window.Type.UTILITY);
        } catch (Exception ignored) {
        }
        f.setSize(1, 1);
        f.setLocationRelativeTo(null);
        try {
            f.setOpacity(0.01f);
        } catch (Exception ignored) {
        }
        try {
            f.setAlwaysOnTop(true);
        } catch (Exception ignored) {
        }
        try {
            f.setVisible(true);
        } catch (Exception ignored) {
        }
        invisibleOwnerFrame = f;
        return invisibleOwnerFrame;
    }

    private static void sendJson(HttpExchange ex, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        addCorsHeaders(ex);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static void sendError(HttpExchange ex, int status, String message) throws IOException {
        sendJson(ex, status, "{\"error\":\"" + escapeJson(message) + "\"}");
    }

    /**
     * PRD 统一错误体：机器可读 errorCode + 人类可读 message（与旧字段 {@code error} 并存时可只依赖前者）。
     */
    public static void sendSessionPolicyError(HttpExchange ex, int httpStatus, String errorCode, String message) throws IOException {
        String body = "{\"errorCode\":\"" + escapeJson(errorCode) + "\",\"message\":\"" + escapeJson(message) + "\"}";
        sendJson(ex, httpStatus, body);
    }

    /**
     * 当前请求位于 {@link #withWebExecutionSession} 的 mount～unmount 之间时，返回本会话工具门面（PRD FR-10）。
     */
    private static WebExecutionSessionTools requireSessionTools() {
        WebExecutionSession s = WebSessionManager.getMountedWebSessionOrNull();
        if (s == null) {
            throw new IllegalStateException("sim/tools API invoked without mounted WebExecutionSession");
        }
        return s.getWebTools();
    }

    @FunctionalInterface
    private interface SimApiHandler {
        void handle(HttpExchange ex) throws IOException;
    }

    /**
     * 模拟器相关 API：校验/建立 Cookie 会话，在全局锁内挂载本会话内存与寄存器快照后执行处理器。
     */
    private static void withWebExecutionSession(HttpExchange ex, SimApiHandler handler) throws IOException {
        if (handleOptions(ex)) {
            return;
        }
        WebExecutionSession session = WebSessionManager.prepareSession(ex, true);
        if (session == null) {
            return;
        }
        synchronized (WebSessionManager.GLOBAL_WEB_SIM_LOCK) {
            // PRD v0.9：他用户 Go 正在 joinSimThread 时不得抢 mount，避免 Globals 串线
            while (WebSessionManager.isBlockedByForeignGoJoin(session)) {
                try {
                    WebSessionManager.GLOBAL_WEB_SIM_LOCK.wait();
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    sendError(ex, 503, "会话锁等待被中断，请重试。");
                    return;
                }
            }
            WebSessionManager.mount(session);
            try {
                handler.handle(ex);
            } finally {
                WebSessionManager.unmount(session);
                WebExecutionSession.clearMemoryOverrideAndGlobalsPointer();
            }
        }
    }

    /**
     * PRD 可选引导：显式建立匿名会话并下发 Set-Cookie（无 Cookie 时创建；已有则刷新活动时间）。
     */
    private static void handleWebSessionBootstrap(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) {
            return;
        }
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        WebExecutionSession session = WebSessionManager.prepareSession(ex, true);
        if (session == null) {
            return;
        }
        sendJson(ex, 200, "{\"ok\":true,\"message\":\"实验会话已就绪\"}");
    }

    /** package-private：{@link WebExecuteSnapshot} 复用同一套 JSON 转义 */
    static String escapeJson(String s) {
        if (s == null) return "";
        // JSON 字符串里所有控制字符 (0x00-0x1F) 都必须转义，
        // 这里至少要处理换行、回车和 TAB，否则带 TAB 的源码行会导致 JSON 解析失败。
        return s
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "")
                .replace("\t", "\\t");
    }

    private static void runOnEDT(Runnable r) {
        if (SwingUtilities.isEventDispatchThread()) {
            r.run();
        } else {
            SwingUtilities.invokeLater(r);
        }
    }

    /**
     * 在 EDT 上同步执行任务，当前线程会阻塞直到任务完成。
     * 仅在需要立刻拿到结果（例如文件选择对话框）时使用。
     */
    private static void runOnEDTAndWait(Runnable r) {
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

    private static VenusUI gui() {
        return (VenusUI) Globals.getGui();
    }

    private static Path projectRoot() {
        return Paths.get(System.getProperty("user.dir")).toAbsolutePath().normalize();
    }

    /**
     * Web 无选中时静默汇编所用的内置示例路径（相对项目根，PRD v2.0：不由 .env 强制约束）。
     * 按顺序选用第一个存在的常规文件。
     */
    private static Path resolveDefaultWebExampleSource() {
        Path root = projectRoot();
        Path[] candidates = new Path[] {
                root.resolve("test/simple_demo.asm"),
                root.resolve("test/helloworld.asm")
        };
        for (Path p : candidates) {
            try {
                if (Files.isRegularFile(p)) {
                    return p.toAbsolutePath().normalize();
                }
            } catch (Exception ignored) {
                // ignore
            }
        }
        return candidates[0].toAbsolutePath().normalize();
    }

    private static String getQueryParam(HttpExchange ex, String name) {
        String query = ex.getRequestURI().getRawQuery();
        if (query == null || query.isEmpty()) return null;
        String prefix = name + "=";
        for (String part : query.split("&")) {
            if (part.startsWith(prefix)) {
                String raw = part.substring(prefix.length());
                try {
                    return URLDecoder.decode(raw, UTF8);
                } catch (Exception ignored) {
                    return raw;
                }
            }
        }
        return null;
    }

    private static String firstNonBlank(String... values) {
        if (values == null) return null;
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    private static String readWindowsEnvViaCmd(String name) {
        if (name == null || name.isBlank()) return null;
        try {
            Process p = new ProcessBuilder("cmd", "/c", "echo", "%" + name + "%").start();
            String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
            p.waitFor();
            if (out.isBlank()) return null;
            String unresolved = "%" + name + "%";
            if (unresolved.equals(out)) return null;
            return out;
        } catch (Exception ignored) {
            return null;
        }
    }

    private static String resolveAiApiKey(String override) {
        String key = firstNonBlank(
                override,
                System.getenv("OPENAI_API_KEY"),
                System.getProperty("OPENAI_API_KEY"),
                dotEnv.get("OPENAI_API_KEY"),
                System.getenv("LARS_OPENAI_API_KEY"),
                System.getProperty("LARS_OPENAI_API_KEY"),
                dotEnv.get("LARS_OPENAI_API_KEY")
        );
        if (key != null && !key.isBlank()) {
            return key.trim();
        }
        String os = System.getProperty("os.name", "").toLowerCase();
        if (os.contains("win")) {
            key = firstNonBlank(
                    readWindowsEnvViaCmd("OPENAI_API_KEY"),
                    readWindowsEnvViaCmd("LARS_OPENAI_API_KEY")
            );
            if (key != null && !key.isBlank()) {
                return key.trim();
            }
        }
        return null;
    }

    private static String resolveAiApiBase(String override) {
        String base = firstNonBlank(
                override,
                System.getenv("OPENAI_BASE_URL"),
                System.getProperty("OPENAI_BASE_URL"),
                dotEnv.get("OPENAI_BASE_URL"),
                System.getenv("LARS_OPENAI_BASE_URL"),
                System.getProperty("LARS_OPENAI_BASE_URL"),
                dotEnv.get("LARS_OPENAI_BASE_URL")
        );
        if (base == null || base.isBlank()) {
            base = "https://api.openai.com";
        }
        base = base.trim();
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base;
    }

    private static String resolveAiModel(String override) {
        String model = firstNonBlank(
                override,
                System.getenv("OPENAI_MODEL"),
                System.getProperty("OPENAI_MODEL"),
                dotEnv.get("OPENAI_MODEL"),
                System.getenv("LARS_OPENAI_MODEL"),
                System.getProperty("LARS_OPENAI_MODEL"),
                dotEnv.get("LARS_OPENAI_MODEL")
        );
        if (model == null || model.isBlank()) {
            model = "gpt-4.1-mini";
        }
        return model.trim();
    }

    private static String summarizeNetworkError(Exception e, String baseUrl) {
        String msg = e == null ? "" : String.valueOf(e.getMessage());
        if (msg.contains("timed out") || msg.contains("getsockopt")) {
            return "连接大模型接口超时：" + baseUrl + "。这通常是网络不可达、代理未配置，或当前环境无法直连 OpenAI。";
        }
        if (msg.contains("UnknownHostException")) {
            return "无法解析大模型服务地址：" + baseUrl + "。请检查 OPENAI_BASE_URL 或网络 DNS。";
        }
        if (msg.contains("SSL") || msg.contains("handshake")) {
            return "与大模型服务建立 HTTPS 连接失败。请检查证书、代理或中转服务配置。";
        }
        return "大模型问答失败：" + msg;
    }

    private static String readRequestBody(HttpExchange ex) throws IOException {
        return new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    }

    private static String readFileIfExists(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) return "";
        Path target = projectRoot().resolve(relativePath).normalize();
        if (!Files.isRegularFile(target)) return "";
        try {
            return Files.readString(target, StandardCharsets.UTF_8);
        } catch (Exception ignored) {
            return "";
        }
    }

    private static String trimForPrompt(String text, int maxLen) {
        if (text == null) return "";
        String normalized = text.trim();
        if (normalized.length() <= maxLen) return normalized;
        return normalized.substring(0, maxLen) + "\n...[内容已截断]";
    }

    private static String buildAiUserPrompt(String question, String currentFilePath, String currentCode, String larsMessages, String runIo) {
        StringBuilder sb = new StringBuilder();
        sb.append("用户问题：\n").append(question == null ? "" : question.trim()).append("\n\n");

        sb.append("项目补充上下文：\n");
        sb.append("- 当前前端页面：LARS Web 前端\n");
        if (currentFilePath != null && !currentFilePath.isBlank()) {
            sb.append("- 当前文件：").append(currentFilePath).append("\n");
        }
        String readme = trimForPrompt(readFileIfExists("README.md"), 3000);
        if (!readme.isEmpty()) {
            sb.append("\nREADME 摘要：\n").append(readme).append("\n");
        }
        String docs = trimForPrompt(readFileIfExists("docs/proj_docs.md"), 5000);
        if (!docs.isEmpty()) {
            sb.append("\n项目文档摘录：\n").append(docs).append("\n");
        }
        if (currentCode != null && !currentCode.isBlank()) {
            sb.append("\n当前编辑器代码：\n").append(trimForPrompt(currentCode, 6000)).append("\n");
        }
        if (larsMessages != null && !larsMessages.isBlank()) {
            sb.append("\nLars Messages：\n").append(trimForPrompt(larsMessages, 2000)).append("\n");
        }
        if (runIo != null && !runIo.isBlank()) {
            sb.append("\nRun I/O：\n").append(trimForPrompt(runIo, 2000)).append("\n");
        }
        sb.append("\n请围绕 Lars 项目回答，给出尽量可执行的建议。若适合，请按“思路 / 涉及文件 / 修改建议 / 验证方式”结构输出。\n");
        return sb.toString();
    }

    private static String postJson(String endpoint, String jsonBody, int timeoutMillis) throws IOException {
        URL url = new URL(endpoint);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setConnectTimeout(timeoutMillis);
        conn.setReadTimeout(timeoutMillis);
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        byte[] body = jsonBody.getBytes(StandardCharsets.UTF_8);
        try (OutputStream os = conn.getOutputStream()) {
            os.write(body);
        }
        int code = conn.getResponseCode();
        java.io.InputStream is = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
        String resp = is == null ? "" : new String(is.readAllBytes(), StandardCharsets.UTF_8);
        if (code >= 400) {
            throw new IOException("HTTP " + code + ": " + resp);
        }
        return resp;
    }

    private static String extractModelText(String json) {
        if (json == null || json.isBlank()) return "";

        // Strategy: find "choices" array, then locate the first message with non-null content.
        // Using extractJsonStringValue which correctly handles escaped quotes.

        // Approach 1: Find "choices" -> first element -> "message" -> "content"
        int choicesIdx = json.indexOf("\"choices\"");
        if (choicesIdx >= 0) {
            int arrStart = json.indexOf('[', choicesIdx);
            if (arrStart >= 0) {
                int arrEnd = findMatchingBracket(json, arrStart, '[', ']');
                if (arrEnd > arrStart) {
                    String choicesArr = json.substring(arrStart + 1, arrEnd);
                    // Find message objects within choices
                    List<String> choiceObjs = splitTopLevelObjects(choicesArr);
                    for (String choiceObj : choiceObjs) {
                        // Find the "message" object
                        int msgIdx = choiceObj.indexOf("\"message\"");
                        if (msgIdx < 0) continue;
                        int msgObjStart = choiceObj.indexOf('{', msgIdx);
                        if (msgObjStart < 0) continue;
                        int msgObjEnd = findMatchingBracket(choiceObj, msgObjStart, '{', '}');
                        if (msgObjEnd < 0) continue;
                        String msgBlock = choiceObj.substring(msgObjStart, msgObjEnd + 1);
                        // Check that content is not null
                        if (msgBlock.contains("\"content\":null") || msgBlock.contains("\"content\": null")) continue;
                        String content = extractJsonStringValue(msgBlock, "content");
                        if (content != null && !content.isBlank()) return content;
                    }
                }
            }
        }

        // Approach 2: Fallback – look for "output_text" (some API formats)
        String outputText = extractJsonStringValue(json, "output_text");
        if (outputText != null && !outputText.isBlank()) return outputText;

        // Approach 3: Try generic content extraction
        String content = extractJsonStringValue(json, "content");
        if (content != null && !content.isBlank()) return content;

        return "";
    }

    private static String resolveEndpoint(String apiBase) {
        if (apiBase == null) return "https://api.openai.com/v1/chat/completions";
        if (apiBase.endsWith("/chat/completions")) return apiBase;
        if (apiBase.endsWith("/v4")) return apiBase + "/chat/completions";
        return apiBase + "/v1/chat/completions";
    }

    private static void handleAiAsk(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }

        String body = readRequestBody(ex);
        String question = extractJsonField(body, "question");
        String currentFilePath = extractJsonField(body, "currentFilePath");
        String currentCode = extractJsonField(body, "currentCode");
        String larsMessages = extractJsonField(body, "larsMessages");
        String runIo = extractJsonField(body, "runIo");

        // Optional custom API settings from frontend
        String customKey = extractJsonField(body, "openai_api_key");
        String customBase = extractJsonField(body, "openai_base_url");
        String customModel = extractJsonField(body, "openai_model");

        if (question == null || question.trim().isEmpty()) {
            sendError(ex, 400, "question is required");
            return;
        }

        String apiKey = resolveAiApiKey(customKey);
        if (apiKey == null || apiKey.isBlank()) {
            sendError(ex, 500, "未检测到 OPENAI_API_KEY。若你刚在 PowerShell 中设置过，请重启 Lars 进程；也可用 -DOPENAI_API_KEY=... 启动。\n当前支持读取：环境变量 OPENAI_API_KEY / LARS_OPENAI_API_KEY，以及同名 Java 系统属性。");
            return;
        }

        String userPrompt = buildAiUserPrompt(question, currentFilePath, currentCode, larsMessages, runIo);
        String model = resolveAiModel(customModel);
        String apiBase = resolveAiApiBase(customBase);
        String endpoint = resolveEndpoint(apiBase);
        String payload = "{" +
                "\"model\":\"" + escapeJson(model) + "\"," +
                "\"messages\":[" +
                "{\"role\":\"system\",\"content\":\"" + escapeJson(AI_SYSTEM_PROMPT) + "\"}," +
                "{\"role\":\"user\",\"content\":\"" + escapeJson(userPrompt) + "\"}" +
                "]}";

        try {
            URL url = new URL(endpoint);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(30000);
            conn.setReadTimeout(120000);
            conn.setDoOutput(true);
            conn.setRequestProperty("Authorization", "Bearer " + apiKey);
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            byte[] bytes = payload.getBytes(StandardCharsets.UTF_8);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(bytes);
            }
            int code = conn.getResponseCode();
            java.io.InputStream is = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
            String responseBody = is == null ? "" : new String(is.readAllBytes(), StandardCharsets.UTF_8);
            if (code >= 400) {
                sendError(ex, 500, "大模型接口调用失败（" + endpoint + "，model=" + model + "）：" + responseBody);
                return;
            }
            String answer = extractModelText(responseBody);
            if (answer == null || answer.isBlank()) {
                answer = "模型已返回结果，但未能解析出文本内容。";
            }
            sendJson(ex, 200, "{\"answer\":\"" + escapeJson(answer) + "\"}");
        } catch (Exception e) {
            sendError(ex, 500, summarizeNetworkError(e, apiBase));
        }
    }

    /**
     * POST /api/ai/ask-stream
     * Streaming variant of /api/ai/ask. Calls the LLM with stream:true and
     * forwards SSE events to the frontend so tokens appear in real time.
     * SSE event format:
     *   event: token
     *   data: <text chunk>
     *   event: done
     *   data: {}
     *   event: error
     *   data: <error message>
     */
    private static void handleAiAskStream(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }

        String body = readRequestBody(ex);
        String question = extractJsonField(body, "question");
        String currentFilePath = extractJsonField(body, "currentFilePath");
        String currentCode = extractJsonField(body, "currentCode");
        String larsMessages = extractJsonField(body, "larsMessages");
        String runIo = extractJsonField(body, "runIo");

        String customKey = extractJsonField(body, "openai_api_key");
        String customBase = extractJsonField(body, "openai_base_url");
        String customModel = extractJsonField(body, "openai_model");

        if (question == null || question.trim().isEmpty()) {
            sendError(ex, 400, "question is required");
            return;
        }

        String apiKey = resolveAiApiKey(customKey);
        if (apiKey == null || apiKey.isBlank()) {
            sendError(ex, 500, "未检测到 OPENAI_API_KEY。");
            return;
        }

        String userPrompt = buildAiUserPrompt(question, currentFilePath, currentCode, larsMessages, runIo);
        String model = resolveAiModel(customModel);
        String apiBase = resolveAiApiBase(customBase);
        String endpoint = resolveEndpoint(apiBase);

        String payload = "{" +
                "\"model\":\"" + escapeJson(model) + "\"," +
                "\"stream\":true," +
                "\"messages\":[" +
                "{\"role\":\"system\",\"content\":\"" + escapeJson(AI_SYSTEM_PROMPT) + "\"}," +
                "{\"role\":\"user\",\"content\":\"" + escapeJson(userPrompt) + "\"}" +
                "]}";

        addCorsHeaders(ex);
        ex.getResponseHeaders().set("Content-Type", "text/event-stream; charset=utf-8");
        ex.getResponseHeaders().set("Cache-Control", "no-cache");
        ex.getResponseHeaders().set("Connection", "keep-alive");
        ex.sendResponseHeaders(200, 0);

        try (OutputStream os = ex.getResponseBody()) {
            URL url = new URL(endpoint);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(30000);
            conn.setReadTimeout(180000);
            conn.setDoOutput(true);
            conn.setRequestProperty("Authorization", "Bearer " + apiKey);
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            byte[] bytes = payload.getBytes(StandardCharsets.UTF_8);
            try (OutputStream cos = conn.getOutputStream()) {
                cos.write(bytes);
            }

            int code = conn.getResponseCode();
            if (code >= 400) {
                java.io.InputStream errIs = conn.getErrorStream();
                String errBody = errIs == null ? "" : new String(errIs.readAllBytes(), StandardCharsets.UTF_8);
                sseSend(os, "error", errBody);
                sseSend(os, "done", "{}");
                return;
            }

            java.io.InputStream is = conn.getInputStream();
            java.io.BufferedReader reader = new java.io.BufferedReader(
                    new java.io.InputStreamReader(is, StandardCharsets.UTF_8));
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("data: ")) {
                    String data = line.substring(6).trim();
                    if ("[DONE]".equals(data)) {
                        break;
                    }
                    String token = extractStreamToken(data);
                    if (token != null) {
                        sseSend(os, "token", token);
                    }
                }
            }
            reader.close();
            sseSend(os, "done", "{}");
        } catch (Exception e) {
            try {
                sseSend(ex.getResponseBody(), "error", summarizeNetworkError(e, apiBase));
                sseSend(ex.getResponseBody(), "done", "{}");
            } catch (Exception ignored) {}
        }
    }

    private static void sseSend(java.io.OutputStream os, String event, String data) throws IOException {
        os.write(("event: " + event + "\n").getBytes(StandardCharsets.UTF_8));
        os.write(("data: " + escapeJson(data) + "\n\n").getBytes(StandardCharsets.UTF_8));
        os.flush();
    }

    private static String extractStreamToken(String json) {
        if (json == null || json.isBlank()) return null;
        int deltaIdx = json.indexOf("\"delta\"");
        if (deltaIdx < 0) return null;
        int braceStart = json.indexOf('{', deltaIdx + 6);
        if (braceStart < 0) return null;
        int braceEnd = findMatchingBracket(json, braceStart, '{', '}');
        if (braceEnd < 0) return null;
        String deltaBlock = json.substring(braceStart, braceEnd + 1);
        return extractJsonStringValue(deltaBlock, "content");
    }

    // --------- AI Chat with Tool Calling (file operations) ---------

    /**
     * POST /api/ai/chat
     * Same request format as /api/ai/ask, but enables tool calling (read/write files).
     * Response: { "answer": "...", "fileOps": [{"op":"write","path":"..."},{"op":"read","path":"..."},...] }
     */
    private static void handleAiChat(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }

        String body = readRequestBody(ex);
        String question = extractJsonField(body, "question");
        String currentFilePath = extractJsonField(body, "currentFilePath");
        String currentCode = extractJsonField(body, "currentCode");
        String larsMessages = extractJsonField(body, "larsMessages");
        String runIo = extractJsonField(body, "runIo");

        // Optional custom API settings from frontend
        String customKey = extractJsonField(body, "openai_api_key");
        String customBase = extractJsonField(body, "openai_base_url");
        String customModel = extractJsonField(body, "openai_model");

        if (question == null || question.trim().isEmpty()) {
            sendError(ex, 400, "question is required");
            return;
        }

        String apiKey = resolveAiApiKey(customKey);
        if (apiKey == null || apiKey.isBlank()) {
            sendError(ex, 500, "未检测到 OPENAI_API_KEY。请用 -DOPENAI_API_KEY=... 启动。");
            return;
        }

        String userPrompt = buildAiUserPrompt(question, currentFilePath, currentCode, larsMessages, runIo);
        String model = resolveAiModel(customModel);
        String apiBase = resolveAiApiBase(customBase);
        String endpoint = resolveEndpoint(apiBase);

        // Build conversation messages
        List<String> messages = new ArrayList<>();
        messages.add("{\"role\":\"system\",\"content\":\"" + escapeJson(AI_CHAT_SYSTEM_PROMPT) + "\"}");
        messages.add("{\"role\":\"user\",\"content\":\"" + escapeJson(userPrompt) + "\"}");

        // Track file operations performed
        List<String> fileOpEntries = new ArrayList<>();

        String answer = null;
        try {
            // Tool calling loop (max 15 rounds to prevent infinite loops)
            for (int round = 0; round < 15; round++) {
                String messagesJson = "[" + String.join(",", messages) + "]";
                String payload = "{\"model\":\"" + escapeJson(model) + "\"," +
                        "\"messages\":" + messagesJson + "," +
                        "\"tools\":" + AI_TOOLS_JSON + "}";

                String responseBody = callLlmApi(endpoint, apiKey, payload);

                // Check if the response contains tool_calls
                if (responseContainsToolCalls(responseBody)) {
                    // Parse tool calls
                    List<AiToolCall> toolCalls = parseAiToolCalls(responseBody);
                    if (toolCalls.isEmpty()) {
                        // Couldn't parse tool calls, treat as text response
                        answer = extractModelText(responseBody);
                        break;
                    }

                    // Add assistant message with tool_calls to conversation history
                    messages.add(buildAssistantToolCallMessage(toolCalls));

                    // Execute each tool call and add results
                    for (AiToolCall tc : toolCalls) {
                        String toolResult = executeAiToolCall(tc, fileOpEntries);
                        messages.add("{\"role\":\"tool\",\"tool_call_id\":\"" +
                                escapeJson(tc.id) + "\",\"content\":\"" +
                                escapeJson(toolResult) + "\"}");
                    }
                } else {
                    // Final text response (no more tool calls)
                    answer = extractModelText(responseBody);
                    break;
                }
            }
        } catch (Exception e) {
            sendError(ex, 500, summarizeNetworkError(e, apiBase));
            return;
        }

        if (answer == null || answer.isBlank()) {
            // Build summary from file operations if text answer is empty
            if (!fileOpEntries.isEmpty()) {
                StringBuilder summary = new StringBuilder("AI 助手已完成以下文件操作：\n");
                for (String entry : fileOpEntries) {
                    String op = extractJsonStringValue(entry, "op");
                    String path = extractJsonStringValue(entry, "path");
                    if ("write".equals(op)) {
                        summary.append("  ✅ 已写入/修改：").append(path).append("\n");
                    } else if ("read".equals(op)) {
                        summary.append("  📖 已读取：").append(path).append("\n");
                    }
                }
                answer = summary.toString();
            } else {
                answer = "AI 助手已完成操作。";
            }
        }

        // Build response JSON
        StringBuilder result = new StringBuilder();
        result.append("{\"answer\":\"").append(escapeJson(answer)).append("\"");
        if (!fileOpEntries.isEmpty()) {
            result.append(",\"fileOps\":[").append(String.join(",", fileOpEntries)).append("]");
        }
        result.append("}");

        sendJson(ex, 200, result.toString());
    }

    /** Call the LLM API and return the response body. Throws on HTTP error. */
    private static String callLlmApi(String endpoint, String apiKey, String payload) throws IOException {
        URL url = new URL(endpoint);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setConnectTimeout(30000);
        conn.setReadTimeout(120000);
        conn.setDoOutput(true);
        conn.setRequestProperty("Authorization", "Bearer " + apiKey);
        conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        byte[] bytes = payload.getBytes(StandardCharsets.UTF_8);
        try (OutputStream os = conn.getOutputStream()) {
            os.write(bytes);
        }
        int code = conn.getResponseCode();
        java.io.InputStream is = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
        String resp = is == null ? "" : new String(is.readAllBytes(), StandardCharsets.UTF_8);
        if (code >= 400) {
            throw new IOException("LLM API HTTP " + code + ": " + resp);
        }
        return resp;
    }


    /** Check if the LLM response contains tool_calls (finish_reason == "tool_calls"). */
    private static boolean responseContainsToolCalls(String responseBody) {
        if (responseBody == null) return false;
        // Primary check: DeepSeek/OpenAI set finish_reason to "tool_calls" when tools should be called
        if (responseBody.contains("\"finish_reason\":\"tool_calls\"") ||
            responseBody.contains("\"finish_reason\": \"tool_calls\"")) {
            return true;
        }
        // Fallback: check for non-empty tool_calls array with function content,
        // but NOT when finish_reason is "stop"
        if (responseBody.contains("\"finish_reason\":\"stop\"") ||
            responseBody.contains("\"finish_reason\": \"stop\"")) {
            return false;
        }
        return responseBody.contains("\"tool_calls\"") &&
                !responseBody.contains("\"tool_calls\":null") &&
                !responseBody.contains("\"tool_calls\": null") &&
                !responseBody.contains("\"tool_calls\":[]") &&
                !responseBody.contains("\"tool_calls\": []") &&
                responseBody.contains("\"function\"");
    }

    /** Simple data holder for a parsed tool call. */
    private static class AiToolCall {
        String id;
        String name;
        String arguments; // raw JSON string
        AiToolCall(String id, String name, String arguments) {
            this.id = id;
            this.name = name;
            this.arguments = arguments;
        }
    }

    /**
     * Parse tool_calls from the LLM response body.
     * Expected format (OpenAI-compatible):
     * {"choices":[{"message":{"role":"assistant","tool_calls":[
     *   {"id":"call_xxx","type":"function","function":{"name":"...","arguments":"..."}}
     * ]},...}]}
     */
    private static List<AiToolCall> parseAiToolCalls(String responseBody) {
        List<AiToolCall> result = new ArrayList<>();
        // Find the tool_calls array
        int tcIdx = responseBody.indexOf("\"tool_calls\"");
        if (tcIdx < 0) return result;
        int arrStart = responseBody.indexOf('[', tcIdx);
        if (arrStart < 0) return result;

        // Find the matching closing bracket for the tool_calls array
        int arrEnd = findMatchingBracket(responseBody, arrStart, '[', ']');
        if (arrEnd < 0) return result;
        String toolCallsArray = responseBody.substring(arrStart + 1, arrEnd);

        // Split into individual tool call objects by finding top-level { }
        List<String> tcBlocks = splitTopLevelObjects(toolCallsArray);
        for (String block : tcBlocks) {
            String id = extractJsonStringValue(block, "id");
            // "function" is a nested object; find name and arguments within it
            int fnIdx = block.indexOf("\"function\"");
            if (fnIdx < 0) continue;
            int fnObjStart = block.indexOf('{', fnIdx);
            if (fnObjStart < 0) continue;
            int fnObjEnd = findMatchingBracket(block, fnObjStart, '{', '}');
            if (fnObjEnd < 0) continue;
            String fnBlock = block.substring(fnObjStart, fnObjEnd + 1);
            String name = extractJsonStringValue(fnBlock, "name");
            String arguments = extractJsonStringValue(fnBlock, "arguments");
            if (id != null && name != null) {
                result.add(new AiToolCall(id, name, arguments != null ? arguments : "{}"));
            }
        }
        return result;
    }

    /** Build the assistant message JSON that includes tool_calls (for conversation history). */
    private static String buildAssistantToolCallMessage(List<AiToolCall> toolCalls) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"role\":\"assistant\",\"content\":null,\"tool_calls\":[");
        for (int i = 0; i < toolCalls.size(); i++) {
            if (i > 0) sb.append(",");
            AiToolCall tc = toolCalls.get(i);
            sb.append("{\"id\":\"").append(escapeJson(tc.id)).append("\",");
            sb.append("\"type\":\"function\",");
            sb.append("\"function\":{\"name\":\"").append(escapeJson(tc.name)).append("\",");
            sb.append("\"arguments\":\"").append(escapeJson(tc.arguments)).append("\"}}");
        }
        sb.append("]}");
        return sb.toString();
    }

    /**
     * Execute a tool call and return the result string.
     * Also records file operations in fileOpEntries.
     */
    private static String executeAiToolCall(AiToolCall tc, List<String> fileOpEntries) {
        Path root = projectRoot();
        try {
            switch (tc.name) {
                case "read_file": {
                    String path = extractJsonStringValue(tc.arguments, "path");
                    if (path == null || path.isBlank()) return "错误：path 参数缺失";
                    Path target = root.resolve(path).normalize();
                    if (!target.startsWith(root)) return "错误：路径不允许超出项目目录";
                    if (!Files.isRegularFile(target)) return "错误：文件不存在 - " + path;
                    String content = Files.readString(target, StandardCharsets.UTF_8);
                    // Limit content size to avoid exceeding token limits
                    if (content.length() > 30000) {
                        content = content.substring(0, 30000) + "\n...[文件内容已截断，共 " + content.length() + " 字符]";
                    }
                    fileOpEntries.add("{\"op\":\"read\",\"path\":\"" + escapeJson(path) + "\"}");
                    return content;
                }
                case "write_file": {
                    String path = extractJsonStringValue(tc.arguments, "path");
                    String content = extractJsonStringValue(tc.arguments, "content");
                    if (path == null || path.isBlank()) return "错误：path 参数缺失";
                    if (content == null) return "错误：content 参数缺失";
                    Path target = root.resolve(path).normalize();
                    if (!target.startsWith(root)) return "错误：路径不允许超出项目目录";
                    // Create parent directories if needed
                    Path parent = target.getParent();
                    if (parent != null && !Files.exists(parent)) {
                        Files.createDirectories(parent);
                    }
                    Files.writeString(target, content, StandardCharsets.UTF_8);
                    fileOpEntries.add("{\"op\":\"write\",\"path\":\"" + escapeJson(path) + "\"}");
                    return "文件已成功写入：" + path;
                }
                case "list_directory": {
                    String path = extractJsonStringValue(tc.arguments, "path");
                    if (path == null) path = "";
                    Path target = path.isEmpty() ? root : root.resolve(path).normalize();
                    if (!target.startsWith(root)) return "错误：路径不允许超出项目目录";
                    if (!Files.isDirectory(target)) return "错误：目录不存在 - " + path;
                    StringBuilder sb = new StringBuilder();
                    try (Stream<Path> entries = Files.list(target)) {
                        entries.sorted().forEach(p -> {
                            String name = p.getFileName().toString();
                            if (Files.isDirectory(p)) name += "/";
                            sb.append(name).append("\n");
                        });
                    }
                    return sb.toString().isEmpty() ? "(空目录)" : sb.toString();
                }
                default:
                    return "错误：未知的工具调用 - " + tc.name;
            }
        } catch (Exception e) {
            return "工具执行异常：" + e.getMessage();
        }
    }

    // --------- JSON parsing helpers for tool calls ---------

    /**
     * Find the position of the matching closing bracket/brace.
     * Handles nested brackets and JSON strings (skips content inside quotes).
     */
    private static int findMatchingBracket(String s, int openPos, char open, char close) {
        int depth = 0;
        boolean inString = false;
        for (int i = openPos; i < s.length(); i++) {
            char c = s.charAt(i);
            if (inString) {
                if (c == '\\' && i + 1 < s.length()) {
                    i++; // skip escaped character
                } else if (c == '"') {
                    inString = false;
                }
            } else {
                if (c == '"') {
                    inString = true;
                } else if (c == open) {
                    depth++;
                } else if (c == close) {
                    depth--;
                    if (depth == 0) return i;
                }
            }
        }
        return -1;
    }

    /**
     * Split a JSON array content (without the outer []) into top-level object strings.
     */
    private static List<String> splitTopLevelObjects(String arrayContent) {
        List<String> objects = new ArrayList<>();
        int i = 0;
        while (i < arrayContent.length()) {
            // Find next '{'
            int start = arrayContent.indexOf('{', i);
            if (start < 0) break;
            int end = findMatchingBracket(arrayContent, start, '{', '}');
            if (end < 0) break;
            objects.add(arrayContent.substring(start, end + 1));
            i = end + 1;
        }
        return objects;
    }

    /**
     * Extract a JSON string value by key from a JSON object string.
     * Handles escaped characters within the value.
     * E.g. extractJsonStringValue({"path":"test.txt"}, "path") => "test.txt"
     */
    private static String extractJsonStringValue(String json, String key) {
        if (json == null || key == null) return null;
        String search = "\"" + key + "\"";
        int keyIdx = json.indexOf(search);
        if (keyIdx < 0) return null;
        int afterKey = keyIdx + search.length();
        // Skip whitespace and colon
        int colonIdx = json.indexOf(':', afterKey);
        if (colonIdx < 0) return null;
        // Skip whitespace after colon
        int j = colonIdx + 1;
        while (j < json.length() && Character.isWhitespace(json.charAt(j))) j++;
        if (j >= json.length() || json.charAt(j) != '"') return null;
        // Read the string value, handling escapes
        j++; // skip opening quote
        StringBuilder sb = new StringBuilder();
        while (j < json.length()) {
            char c = json.charAt(j);
            if (c == '\\' && j + 1 < json.length()) {
                char next = json.charAt(j + 1);
                switch (next) {
                    case '"': sb.append('"'); break;
                    case '\\': sb.append('\\'); break;
                    case 'n': sb.append('\n'); break;
                    case 'r': sb.append('\r'); break;
                    case 't': sb.append('\t'); break;
                    case '/': sb.append('/'); break;
                    default: sb.append('\\').append(next); break;
                }
                j += 2;
            } else if (c == '"') {
                break; // end of string
            } else {
                sb.append(c);
                j++;
            }
        }
        return sb.toString();
    }

    private static String extractJsonField(String json, String field) {
        if (json == null || json.isBlank() || field == null || field.isBlank()) return null;
        Pattern p = Pattern.compile("\\\"" + Pattern.quote(field) + "\\\"\\s*:\\s*\\\"(.*?)\\\"", Pattern.DOTALL);
        Matcher m = p.matcher(json);
        if (!m.find()) return null;
        return m.group(1)
                .replace("\\n", "\n")
                .replace("\\t", "\t")
                .replace("\\\"", "\"")
                .replace("\\\\", "\\");
    }

    // --------- 前端页面（根路径） ---------

    private static void handleRoot(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        String path = ex.getRequestURI().getPath();
        if (path == null || path.isEmpty()) path = "/";

        Path root = projectRoot();
        Path target;
        String contentType;

        if ("/".equals(path) || "/index.html".equalsIgnoreCase(path)) {
            target = root.resolve("front_end/index.html");
            contentType = "text/html; charset=utf-8";
        } else if (path.equals("/styles.css")) {
            target = root.resolve("front_end/styles.css");
            contentType = "text/css; charset=utf-8";
        } else if (path.startsWith("/js/") || path.startsWith("/images/")) {
            String rel = path.substring(1);
            target = root.resolve("front_end/" + rel).normalize();
            if (!target.startsWith(root) || !Files.isRegularFile(target)) {
                sendHtmlError(ex, 404, "Not Found: " + path);
                return;
            }
            if (path.endsWith(".js")) {
                contentType = "application/javascript; charset=utf-8";
            } else if (path.endsWith(".png")) {
                contentType = "image/png";
            } else if (path.endsWith(".jpg") || path.endsWith(".jpeg")) {
                contentType = "image/jpeg";
            } else if (path.endsWith(".gif")) {
                contentType = "image/gif";
            } else {
                contentType = "application/octet-stream";
            }
        } else if (path.startsWith("/web/")) {
            // 静态资源，例如 /web/open-file-dialog.js
            String rel = path.substring(1); // 去掉前导 /
            target = root.resolve(rel).normalize();
            if (!target.startsWith(root) || !Files.isRegularFile(target)) {
                sendHtmlError(ex, 404, "Not Found");
                return;
            }
            if (path.endsWith(".js")) {
                contentType = "application/javascript; charset=utf-8";
            } else if (path.endsWith(".css")) {
                contentType = "text/css; charset=utf-8";
            } else if (path.endsWith(".html")) {
                contentType = "text/html; charset=utf-8";
            } else {
                contentType = "text/plain; charset=utf-8";
            }
        } else {
            sendHtmlError(ex, 404, "Not Found");
            return;
        }

        if (!Files.isRegularFile(target)) {
            sendHtmlError(ex, 404, "File not found: " + target.toString());
            return;
        }

        byte[] body = Files.readAllBytes(target);
        addCorsHeaders(ex);
        ex.getResponseHeaders().set("Content-Type", contentType);
        ex.getResponseHeaders().set("Cache-Control", "no-cache, must-revalidate");
        ex.sendResponseHeaders(200, body.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(body);
        }
    }

    private static void sendHtmlError(HttpExchange ex, int status, String message) throws IOException {
        String html = "<!DOCTYPE html><html><head><meta charset=\"utf-8\"><title>LARS</title></head><body><h1>" + status + "</h1><p>" + escapeHtml(message) + "</p></body></html>";
        byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
        addCorsHeaders(ex);
        ex.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    // --------- Filesystem (project tree & file read) ---------

    private static void handleFsRoots(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "GET required");
            return;
        }
        java.util.List<String> items = new java.util.ArrayList<>();
        String desktopPath = "";
        try {
            javax.swing.filechooser.FileSystemView fsv = javax.swing.filechooser.FileSystemView.getFileSystemView();
            java.io.File desktop = fsv.getHomeDirectory();
            if (desktop != null) {
                desktopPath = desktop.getAbsolutePath().replace('\\', '/');
            }
        } catch (Exception ignored) {}
        if (!desktopPath.isEmpty()) {
            items.add("{\"path\":\"" + escapeJson(desktopPath) + "\",\"name\":\"Desktop\",\"icon\":\"desktop\"}");
        }
        java.io.File[] roots = java.io.File.listRoots();
        if (roots != null) {
            for (java.io.File r : roots) {
                String path = r.getAbsolutePath().replace('\\', '/');
                items.add("{\"path\":\"" + escapeJson(path) + "\",\"name\":\"" + escapeJson(path) + "\",\"icon\":\"drive\"}");
            }
        }
        sendJson(ex, 200, "{\"roots\":[" + String.join(",", items) + "]}");
    }

    private static void handleFsTree(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "GET required");
            return;
        }
        Path defaultRoot = projectRoot();
        String reqPath = getQueryParam(ex, "path");
        String reqDepth = getQueryParam(ex, "depth");
        int depth = 5;
        try {
            if (reqDepth != null && !reqDepth.isEmpty()) {
                depth = Math.max(1, Math.min(8, Integer.parseInt(reqDepth)));
            }
        } catch (NumberFormatException ignored) {
            depth = 5;
        }

        Path root = defaultRoot;
        if (reqPath != null && !reqPath.isEmpty()) {
            Path p = Paths.get(reqPath);
            root = (p.isAbsolute() ? p : defaultRoot.resolve(p)).toAbsolutePath().normalize();
        }
        if (!Files.isDirectory(root)) {
            sendError(ex, 404, "Directory not found");
            return;
        }
        String rootName = root.getFileName() != null ? root.getFileName().toString() : root.toString();
        String rootPath = root.toString().replace('\\', '/');
        String parentPath = "";
        if (root.getParent() != null) {
            parentPath = root.getParent().toString().replace('\\', '/');
        }
        StringBuilder sb = new StringBuilder();
        sb.append("{\"rootName\":\"").append(escapeJson(rootName))
                .append("\",\"rootPath\":\"").append(escapeJson(rootPath))
                .append("\",\"parentPath\":\"").append(escapeJson(parentPath))
                .append("\",\"entries\":[");
        boolean[] first = new boolean[]{true};
        final Path walkRoot = root;
        try (Stream<Path> stream = Files.walk(walkRoot, depth)) {
            stream
                    .filter(p -> !walkRoot.equals(p))
                    .filter(p -> !containsHiddenPathSegment(walkRoot, p))
                    .forEach(p -> {
                        try {
                            Path rel = walkRoot.relativize(p);
                            String relStr = rel.toString().replace('\\', '/');
                            String type = Files.isDirectory(p) ? "dir" : "file";
                            String absPath = p.toString().replace('\\', '/');
                            if (!first[0]) sb.append(',');
                            first[0] = false;
                            sb.append("{\"type\":\"").append(type)
                                    .append("\",\"path\":\"").append(escapeJson(relStr))
                                    .append("\",\"absPath\":\"").append(escapeJson(absPath)).append("\"}");
                        } catch (Exception ignored) {
                        }
                    });
        } catch (IOException e) {
            sendJson(ex, 500, "{\"error\":\"" + escapeJson(e.getMessage()) + "\"}");
            return;
        }
        sb.append("]}");
        sendJson(ex, 200, sb.toString());
    }

    private static boolean containsHiddenPathSegment(Path root, Path target) {
        try {
            Path rel = root.relativize(target);
            for (Path segment : rel) {
                String name = segment == null ? "" : String.valueOf(segment.getFileName());
                if (name.startsWith(".")) {
                    return true;
                }
            }
        } catch (Exception ignored) {
            // relativize 失败时退回到文件名判断
        }

        try {
            Path fileName = target.getFileName();
            if (fileName != null && String.valueOf(fileName).startsWith(".")) {
                return true;
            }
        } catch (Exception ignored) {
            // ignore
        }

        try {
            return Files.isHidden(target);
        } catch (Exception ignored) {
            return false;
        }
    }

    private static void handleFsFile(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "GET required");
            return;
        }
        String relPath = getQueryParam(ex, "path");
        if (relPath == null || relPath.isEmpty()) {
            sendError(ex, 400, "path is required");
            return;
        }
        Path root = projectRoot();
        Path raw = Paths.get(relPath);
        Path target = raw.isAbsolute() ? raw.normalize() : root.resolve(relPath).normalize();
        if (!Files.isRegularFile(target)) {
            sendError(ex, 404, "File not found");
            return;
        }
        byte[] bytes = Files.readAllBytes(target);
        addCorsHeaders(ex);
        ex.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
        ex.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    /**
     * Save editor content to an existing file path.
     * Request:
     *   POST /api/fs/save?path=<absoluteOrRelativePath>
     *   Body: text/plain (UTF-8)
     */
    private static void handleFsSave(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        String reqPath = getQueryParam(ex, "path");
        if (reqPath == null || reqPath.isBlank()) {
            sendError(ex, 400, "path is required");
            return;
        }

        Path root = projectRoot();
        Path raw = Paths.get(reqPath);
        Path target = raw.isAbsolute() ? raw.normalize() : root.resolve(reqPath).normalize();
        if (Files.exists(target) && !Files.isRegularFile(target)) {
            sendError(ex, 400, "Target is not a regular file");
            return;
        }
        Path parent = target.getParent();
        if (parent != null && !Files.exists(parent)) {
            try {
                Files.createDirectories(parent);
            } catch (Exception e) {
                sendError(ex, 500, "Cannot create directory: " + e.getMessage());
                return;
            }
        }

        String content = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        try {
            Files.writeString(
                    target,
                    content,
                    StandardCharsets.UTF_8,
                    java.nio.file.StandardOpenOption.CREATE,
                    java.nio.file.StandardOpenOption.TRUNCATE_EXISTING,
                    java.nio.file.StandardOpenOption.WRITE
            );
        } catch (Exception e) {
            sendError(ex, 500, "Save failed: " + e.getMessage());
            return;
        }

        String abs = target.toString().replace('\\', '/');
        sendJson(ex, 200, "{\"status\":\"saved\",\"path\":\"" + escapeJson(abs) + "\"}");
    }

    private static void handleFsOpenFile(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "GET required");
            return;
        }

        final Path root = projectRoot();
        final Path initialDir = root.getRoot() != null ? root.getRoot() : root;
        final Path[] selectedHolder = new Path[1];

        runOnEDTAndWait(() -> {
            javax.swing.JFileChooser chooser = new javax.swing.JFileChooser(initialDir.toFile());
            chooser.setFileSelectionMode(javax.swing.JFileChooser.FILES_ONLY);
            chooser.setDialogTitle("打开");
            int result = chooser.showOpenDialog(null);
            if (result == javax.swing.JFileChooser.APPROVE_OPTION) {
                selectedHolder[0] = chooser.getSelectedFile().toPath().toAbsolutePath().normalize();
            }
        });

        if (selectedHolder[0] == null) {
            sendError(ex, 400, "No file selected");
            return;
        }

        Path selected = selectedHolder[0];
        if (!Files.isRegularFile(selected)) {
            sendError(ex, 400, "Selected path is not a regular file");
            return;
        }

        String text = new String(Files.readAllBytes(selected), StandardCharsets.UTF_8);
        String abs = selected.toString().replace('\\', '/');
        String name = selected.getFileName() != null ? selected.getFileName().toString() : abs;
        String json = "{\"path\":\"" + escapeJson(abs) + "\",\"name\":\"" + escapeJson(name) + "\",\"content\":\"" + escapeJson(text) + "\"}";
        sendJson(ex, 200, json);
    }

    private static void handleOpenFolder(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }

        String path = getQueryParam(ex, "path");
        if (path == null || path.isBlank()) {
            sendError(ex, 400, "Path parameter is required");
            return;
        }

        try {
            Path root = projectRoot();
            Path rawPath = Paths.get(path);
            Path targetPath = rawPath.isAbsolute() ? rawPath.normalize() : root.resolve(path).normalize();

            if (!Files.exists(targetPath)) {
                sendError(ex, 404, "Path does not exist: " + path);
                return;
            }

            if (!Files.isDirectory(targetPath)) {
                sendError(ex, 400, "Path is not a directory: " + path);
                return;
            }

            String abs = targetPath.toString().replace('\\', '/');
            String folderName = targetPath.getFileName().toString();
            String json = "{\"path\":\"" + escapeJson(abs) + "\",\"name\":\"" + escapeJson(folderName) + "\"}";
            sendJson(ex, 200, json);
        } catch (Exception e) {
            sendError(ex, 500, "Failed to open folder: " + e.getMessage());
        }
    }

    // --------- Run control ---------

    private static void handleRunAssemble(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        runOnEDTAndWait(() -> gui().getRunAssembleAction().actionPerformed(null));
        snapshotAssembledProgramsForLabelsIntoSession();
        sendJson(ex, 200, "{\"status\":\"ok\"}");
    }

    /**
     * Web 前端专用的 Assemble：根据前端当前选中的真实文件路径进行汇编，
     * 而不是依赖桌面端编辑器当前打开的文件。
     *
     * 调用方式示例：
     *   POST /api/run/assemble-web?path=test/xxx.asm
     */
    private static void handleRunAssembleWeb(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        String query = ex.getRequestURI().getRawQuery();
        String relPath = null;
        if (query != null) {
            String[] parts = query.split("&");
            for (String p : parts) {
                int eq = p.indexOf('=');
                if (eq > 0 && p.substring(0, eq).equals("path")) {
                    String raw = p.substring(eq + 1);
                    relPath = java.net.URLDecoder.decode(raw, java.nio.charset.StandardCharsets.UTF_8);
                    break;
                }
            }
        }
        Path target;
        String pathForJson;
        if (relPath == null || relPath.isEmpty()) {
            // PRD v2.0：无 path 时由实现提供内置示例（不由 .env 强制）
            target = resolveDefaultWebExampleSource();
            pathForJson = target.getFileName() != null ? target.getFileName().toString() : target.toString();
        } else {
            Path root = projectRoot();
            Path raw = Paths.get(relPath);
            target = raw.isAbsolute() ? raw.normalize() : root.resolve(relPath).normalize();
            pathForJson = relPath;
        }
        if (!Files.isRegularFile(target)) {
            sendError(ex, 404, "Source file not found: " + pathForJson);
            return;
        }

        try {
            assembleByTargetFile(target);
        } catch (Exception e) {
            String detailed = extractAssembleErrorReport(e);
            sendError(ex, 500, detailed != null ? detailed : ("Assemble failed: " + e.getMessage()));
            return;
        }
        sendJson(ex, 200, "{\"status\":\"ok\",\"path\":\"" + escapeJson(pathForJson) + "\"}");
    }

    /**
     * Web 前端专用的 Assemble（源码版）：直接接收编辑区源码，不依赖打开文件路径。
     * 调用方式示例：{@code POST /api/run/assemble-source?name=buffer.asm&path=逻辑或绝对路径}，body 为纯文本源码。
     */
    private static void handleRunAssembleSource(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }

        String source = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        if (source == null || source.trim().isEmpty()) {
            sendError(ex, 400, "Empty source");
            return;
        }

        String name = getQueryParam(ex, "name");
        if (name == null || name.isBlank()) {
            name = "buffer.asm";
        }
        // Optional: real project path so error messages match the desktop GUI (not %TEMP% copy).
        String logicalPathForErrors = getQueryParam(ex, "path");
        if (logicalPathForErrors == null || logicalPathForErrors.isBlank()) {
            logicalPathForErrors = name;
        }

        Path temp = null;
        try {
            temp = Files.createTempFile("lars-web-", ".asm");
            Files.writeString(temp, source, StandardCharsets.UTF_8);
            assembleByTargetFile(temp, normalizeLogicalPathForWeb(logicalPathForErrors));
            sendJson(ex, 200, "{\"status\":\"ok\",\"path\":\"" + escapeJson(name) + "\"}");
        } catch (Exception e) {
            String detailed = extractAssembleErrorReport(e);
            sendError(ex, 500, detailed != null ? detailed : ("Assemble from source failed: " + e.getMessage()));
        } finally {
            if (temp != null) {
                try {
                    Files.deleteIfExists(temp);
                } catch (Exception ignored) {
                }
            }
        }
    }

    /**
     * Normalizes a path from the web client for display in assembler errors.
     * Absolute paths are normalized; relative paths are returned as-is (e.g. {@code buffer.asm}).
     */
    private static String normalizeLogicalPathForWeb(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String s = raw.trim();
        try {
            Path p = Paths.get(s);
            if (p.isAbsolute()) {
                return p.normalize().toString();
            }
        } catch (Exception ignored) {
            // ignore
        }
        return s;
    }

    // 给 Web 前端复用的“按目标文件汇编”逻辑（路径模式与源码临时文件模式都走这里）
    private static void assembleByTargetFile(Path target) {
        assembleByTargetFile(target, null);
    }

    /**
     * @param logicalPathForErrors 若不为 null，汇编报错中的文件名使用该路径（源码仍从 {@code target} 读取）。
     */
    private static void assembleByTargetFile(Path target, String logicalPathForErrors) {
        try {
            if (logicalPathForErrors != null && !logicalPathForErrors.isBlank()) {
                FileStatus.setLogicalSourcePathForDisplay(logicalPathForErrors);
            } else {
                FileStatus.setLogicalSourcePathForDisplay(null);
            }

            runOnEDTAndWait(() -> {
                java.io.File f = target.toFile();
                FileStatus.setFile(f);
                FileStatus.setName(f.getPath());
                // 标记为“已打开、未修改”状态，避免触发桌面端的保存逻辑
                FileStatus.set(FileStatus.NOT_EDITED);
                try {
                    Globals.getGui().getMessagesPane().clearLarsMessages();
                    // 与会话级 Run I/O 缓冲一致：新汇编不应残留上一程序的仿真输出（PRD §6.2）
                    Globals.getGui().getMessagesPane().clearRunMessages();
                } catch (Exception ignored) {}
                gui().getRunAssembleAction().actionPerformed(null);
            });

            // 某些情况下 RunAssembleAction 不会正确填充 Globals.program，做一次兜底汇编。
            boolean needFallback = false;
            try {
                if (Globals.program == null) {
                    needFallback = true;
                } else {
                    @SuppressWarnings("unchecked")
                    java.util.List<ProgramStatement> machineList = Globals.program.getMachineList();
                    if (machineList == null || machineList.isEmpty()) {
                        needFallback = true;
                    }
                }
            } catch (Exception ignored) {
                needFallback = true;
            }

            if (needFallback) {
                try {
                    Globals.program = new LoongArchprogram();
                    java.util.ArrayList<String> filesToAssemble = new java.util.ArrayList<>();
                    filesToAssemble.add(target.toString());

                    String exceptionHandler = null;
                    if (Globals.getSettings().getExceptionHandlerEnabled()
                            && Globals.getSettings().getExceptionHandler() != null
                            && Globals.getSettings().getExceptionHandler().length() > 0) {
                        exceptionHandler = Globals.getSettings().getExceptionHandler();
                    }

                    String displayLead = FileStatus.getLogicalSourcePathForDisplay();
                    java.util.ArrayList<LoongArchprogram> progs =
                            Globals.program.prepareFilesForAssembly(filesToAssemble, target.toString(), exceptionHandler, displayLead);
                    Globals.program.assemble(progs,
                            Globals.getSettings().getExtendedAssemblerEnabled(),
                            Globals.getSettings().getWarningsAreErrors());
                } catch (Exception e) {
                    throw new RuntimeException("Fallback assemble failed: " + e.getMessage(), e);
                }
            }
            WebExecuteSnapshot.clearBaseline();
            // PRD FR-12：把多文件汇编列表固化到当前 Web 会话，避免依赖 RunAssembleAction 静态字段被其他会话覆盖
            snapshotAssembledProgramsForLabelsIntoSession();
        } finally {
            FileStatus.setLogicalSourcePathForDisplay(null);
        }
    }

    /**
     * 成功汇编后调用：将 {@link RunAssembleAction#getLoongArchprogramsToAssemble()} 或兜底主程序写入当前挂载会话。
     */
    private static void snapshotAssembledProgramsForLabelsIntoSession() {
        WebExecutionSession s = WebSessionManager.getMountedWebSessionOrNull();
        if (s == null) {
            return;
        }
        @SuppressWarnings("unchecked")
        ArrayList<LoongArchprogram> fromStatic = RunAssembleAction.getLoongArchprogramsToAssemble();
        if (fromStatic != null && !fromStatic.isEmpty()) {
            s.setAssembledProgramsForLabelsSnapshot(fromStatic);
            return;
        }
        if (Globals.program != null) {
            ArrayList<LoongArchprogram> one = new ArrayList<>();
            one.add(Globals.program);
            s.setAssembledProgramsForLabelsSnapshot(one);
        }
    }

    /**
     * 统一 Execute 视图快照（摘要、文本段高亮、标签、数据段高亮与单元格差异、寄存器差异）。
     * 与桌面 Execute 窗使用同一模拟器状态；{@link WebExecuteSnapshot#notifyGuiRefreshedFromSwing()} 在 GUI 刷新后递增 guiSerial 供 Web 轮询。
     */
    private static void handleExecuteSnapshot(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "GET required");
            return;
        }
        String segment = "data";
        int offsetRows = 0;
        int rowsCount = DATA_SEGMENT_ROWS_PER_PAGE_DEFAULT;
        String query = ex.getRequestURI().getRawQuery();
        if (query != null) {
            String[] parts = query.split("&");
            for (String p : parts) {
                int eq = p.indexOf('=');
                if (eq <= 0) continue;
                String key = p.substring(0, eq);
                String val = p.substring(eq + 1);
                if ("segment".equals(key)) {
                    segment = URLDecoder.decode(val, StandardCharsets.UTF_8);
                } else if ("offsetRows".equals(key)) {
                    try {
                        offsetRows = Integer.parseInt(URLDecoder.decode(val, StandardCharsets.UTF_8));
                        if (offsetRows < 0) offsetRows = 0;
                    } catch (NumberFormatException ignored) { }
                } else if ("rows".equals(key)) {
                    try {
                        int r = Integer.parseInt(URLDecoder.decode(val, StandardCharsets.UTF_8));
                        rowsCount = Math.max(1, Math.min(32, r));
                    } catch (NumberFormatException ignored) {
                        rowsCount = DATA_SEGMENT_ROWS_PER_PAGE_DEFAULT;
                    }
                }
            }
        }
        String json = WebExecuteSnapshot.buildSnapshotJson(segment, offsetRows, rowsCount);
        sendJson(ex, 200, json);
    }

    /**
     * Try to recover the same assembler error report text used by the GUI
     * (e.g. "Error in ... line ... column ...").
     * If the failure is not a ProcessingException, include the root cause type/message
     * so web clients do not lose the real exception behind InvocationTargetException.
     */
    private static String extractAssembleErrorReport(Throwable t) {
        Throwable cur = t;
        Throwable root = t;
        while (cur != null) {
            root = cur;
            if (cur instanceof ProcessingException) {
                ProcessingException pe = (ProcessingException) cur;
                try {
                    if (pe.errors() != null) {
                        String report = pe.errors().generateErrorAndWarningReport();
                        if (report != null && !report.isBlank()) {
                            return report;
                        }
                    }
                } catch (Exception ignored) {
                    // ignore and continue fallback
                }
                if (pe.getMessage() != null && !pe.getMessage().isBlank()) {
                    return pe.getMessage();
                }
            }
            cur = cur.getCause();
        }

        if (root != null) {
            String type = root.getClass().getName();
            String message = root.getMessage();
            if (message != null && !message.isBlank()) {
                return type + ": " + message;
            }
            return type;
        }
        return null;
    }

    private static void handleBreakpointToggle(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        String addrStr = extractJsonStringField(body, "address");
        if (addrStr == null || addrStr.isBlank()) {
            sendError(ex, 400, "Missing address");
            return;
        }
        long addr;
        try {
            addr = Long.decode(addrStr.trim());
        } catch (NumberFormatException nfe) {
            sendError(ex, 400, "Invalid address");
            return;
        }
        final long finalAddr = addr;
        final boolean[] result = {false};
        runOnEDTAndWait(() -> {
            try {
                if (Globals.getGui() != null) {
                    result[0] = Globals.getGui().getMainPane().getExecutePane()
                            .getTextSegmentWindow().toggleBreakpointAtAddress(finalAddr);
                }
            } catch (Exception ignored) {}
        });
        sendJson(ex, 200, "{\"status\":\"ok\",\"address\":" + finalAddr + ",\"breakpoint\":" + result[0] + "}");
    }

    private static void handleBreakpointsClear(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        runOnEDTAndWait(() -> {
            try {
                if (Globals.getGui() != null) {
                    Globals.getGui().getMainPane().getExecutePane()
                            .getTextSegmentWindow().clearAllBreakpoints();
                }
            } catch (Exception ignored) {}
        });
        sendJson(ex, 200, "{\"status\":\"ok\"}");
    }

    /**
     * PRD v0.9 / FR-13：在 {@link Simulator#joinSimThreadForWebApi} 前释放 {@link WebSessionManager#GLOBAL_WEB_SIM_LOCK}，
     * 使同一会话的 {@code POST /api/run/stop} 可进入 EDT 调用 {@link Simulator#stopExecution}，真正打断连续仿真；
     * 他用户请求则在 mount 前 wait，直至本会话 join 结束。
     */
    private static void handleRunGo(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        WebExecutionSession session = WebSessionManager.prepareSession(ex, true);
        if (session == null) {
            return;
        }
        try {
            synchronized (WebSessionManager.GLOBAL_WEB_SIM_LOCK) {
                while (WebSessionManager.goJoinExclusiveOwner != null) {
                    try {
                        WebSessionManager.GLOBAL_WEB_SIM_LOCK.wait();
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        sendError(ex, 503, "仿真启动等待被中断，请重试。");
                        return;
                    }
                }
                WebSessionManager.mount(session);
                runOnEDTAndWait(() -> gui().getRunGoAction().actionPerformed(null));
                WebSessionManager.setGoJoinExclusiveOwner(session);
            }
            Simulator.getInstance().joinSimThreadForWebApi();
        } finally {
            synchronized (WebSessionManager.GLOBAL_WEB_SIM_LOCK) {
                try {
                    if (WebSessionManager.getMountedWebSessionOrNull() == session) {
                        WebSessionManager.unmount(session);
                        WebExecutionSession.clearMemoryOverrideAndGlobalsPointer();
                    }
                } finally {
                    WebSessionManager.clearGoJoinExclusiveOwnerNotifyAll();
                }
            }
        }
        sendJson(ex, 200, "{\"status\":\"started\"}");
    }

    private static void handleRunStep(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        runOnEDTAndWait(() -> gui().getRunStepAction().actionPerformed(null));
        Simulator.getInstance().joinSimThreadForWebApi();
        sendJson(ex, 200, "{\"status\":\"stepped\"}");
    }

    private static void handleRunReset(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        runOnEDTAndWait(() -> gui().getRunResetAction().actionPerformed(null));
        sendJson(ex, 200, "{\"status\":\"reset\"}");
    }

    private static void handleRunBackstep(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        // 与 RunBackstepAction.actionPerformed 一致：先 inDelaySlot，再 backStep，再刷新桌面 Execute 窗
        //（文本段高亮、寄存器、数据段）。仅调用 BackStepper.backStep() 会导致 Web 与模拟器状态一致但 Swing 不重绘。
        runOnEDTAndWait(() -> {
            if (Globals.program == null || Globals.program.getBackStepper() == null) {
                WebExecuteSnapshot.notifyGuiRefreshedFromSwing();
                return;
            }
            if (!FileStatus.isAssembled()) {
                WebExecuteSnapshot.notifyGuiRefreshedFromSwing();
                return;
            }
            VenusUI ui = gui();
            ExecutePane executePane = ui.getMainPane().getExecutePane();
            ui.setStarted(true);
            ui.getMessagesPane().selectRunMessageTab();
            executePane.getTextSegmentWindow().setCodeHighlighting(true);

            boolean inDelaySlot = Globals.program.getBackStepper().inDelaySlot();
            Memory.getInstance().addObserver(executePane.getDataSegmentWindow());
            RegisterFile64.addRegistersObserver(executePane.getRegistersWindow());
            Coprocessor0.addRegistersObserver(executePane.getCoprocessor0Window());
            Coprocessor1.addRegistersObserver(executePane.getCoprocessor1Window());
            Globals.program.getBackStepper().backStep();
            Memory.getInstance().deleteObserver(executePane.getDataSegmentWindow());
            RegisterFile64.deleteRegistersObserver(executePane.getRegistersWindow());
            executePane.getRegistersWindow().updateRegisters();
            executePane.getCoprocessor1Window().updateRegisters();
            executePane.getCoprocessor0Window().updateRegisters();
            executePane.getDataSegmentWindow().updateValues();
            executePane.getTextSegmentWindow().highlightStepAtPC(inDelaySlot);
            FileStatus.set(FileStatus.RUNNABLE);
            ui.setReset(false);
            WebExecuteSnapshot.notifyGuiRefreshedFromSwing();
        });
        sendJson(ex, 200, "{\"status\":\"backstep\"}");
    }

    /**
     * PRD v0.9：若本会话 Go 正在 join 外阻塞，本方法仍须能 mount 并下发 stop；此时不得 unmount（由 Go 的 finally 负责），
     * 且不得与 Go 线程并发 {@link Simulator#joinSimThreadForWebApi}。
     */
    private static void handleRunStop(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        WebExecutionSession session = WebSessionManager.prepareSession(ex, true);
        if (session == null) {
            return;
        }
        synchronized (WebSessionManager.GLOBAL_WEB_SIM_LOCK) {
            while (WebSessionManager.isBlockedByForeignGoJoin(session)) {
                try {
                    WebSessionManager.GLOBAL_WEB_SIM_LOCK.wait();
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    sendError(ex, 503, "Stop 等待被中断，请重试。");
                    return;
                }
            }
            WebSessionManager.mount(session);
            boolean deferUnmount = WebSessionManager.isGoJoinExclusiveFor(session);
            try {
                runOnEDTAndWait(() -> gui().getRunStopAction().actionPerformed(null));
                if (!deferUnmount) {
                    Simulator.getInstance().joinSimThreadForWebApi();
                }
            } finally {
                if (!deferUnmount) {
                    WebSessionManager.unmount(session);
                    WebExecutionSession.clearMemoryOverrideAndGlobalsPointer();
                }
            }
        }
        sendJson(ex, 200, "{\"status\":\"stopped\"}");
    }

    // --------- State summary & Execute panes ---------

    private static void handleStateSummary(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "GET required");
            return;
        }
        int valueBase = NumberDisplayBaseChooser.getBase(Globals.getSettings().getDisplayValuesInHex());
        long pc = RegisterFile64.getProgramCounterLong();
        String pcStr = NumberDisplayBaseChooser.formatUnsignedInteger(pc, valueBase);
        String lastInstr = "";
        try {
            if (Globals.memory != null && pc >= 4) {
                ProgramStatement st = Globals.memory.getStatement((int) (pc - 4));
                if (st != null) lastInstr = st.getPrintableBasicAssemblyStatement();
            }
        } catch (Exception ignored) { }
        int menuState = VenusUI.getMenuState();
        String runState = (menuState == FileStatus.RUNNING) ? "running" : "paused";
        // 额外返回原始 PC 数值，方便前端高亮当前指令
        String json = "{\"pc\":\"" + escapeJson(pcStr) + "\",\"pcRaw\":" + pc + ",\"lastInstruction\":\"" + escapeJson(lastInstr) + "\",\"stepsExecuted\":0,\"runState\":\"" + runState + "\"}";
        sendJson(ex, 200, json);
    }

    /**
     * X-Ray 与单步展示：暂停时应显示「刚执行完」的那条指令（含分支/异常的真实执行地址），
     * 寄存器 PC 在每条指令译码前已 +4，单步停止后指向「下一条」取指地址。
     * {@link Memory#lastExecutedInstructionAddress} 由 {@link lars.simulator.Simulator} 在每条指令执行前写入。
     * 连续运行（RUNNING）时仍用当前 PC，与取指观测一致。
     */
    private static void handleExecutePc(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "GET required");
            return;
        }
        long pc = RegisterFile64.getProgramCounterLong();
        int menuState = VenusUI.getMenuState();
        boolean running = (menuState == FileStatus.RUNNING);
        long instrAddr = pc;
        if (!running) {
            long lastEx = Memory.lastExecutedInstructionAddress;
            if (lastEx >= 0) {
                instrAddr = lastEx;
            }
        }
        int instrWord = 0;
        ProgramStatement stmtAtPc = null;
        if (Globals.memory != null) {
            // 用户态/内核文本段禁止直接 getWord（会抛 AddressErrorException），必须与取指一致用 getStatement
            try {
                stmtAtPc = Globals.memory.getStatement((int) instrAddr);
                if (stmtAtPc != null) {
                    instrWord = stmtAtPc.getBinaryStatement();
                }
            } catch (Exception ignored) {
                stmtAtPc = null;
            }
            if (stmtAtPc == null) {
                // 落在数据段等极少数情况再尝试普通读字（用 instrAddr）
                try {
                    instrWord = Globals.memory.getWord((int) instrAddr);
                } catch (Exception ignored) {
                    instrWord = 0;
                }
            }
        }

        // Format as 8-digit hex string without 0x prefix to simplify JS parsing
        String instrHex = String.format("%08x", instrWord);
        String pcHex = String.format("%08x", pc);
        // 与 GUI 机器码显示一致的 32 位 0/1 串（高位在前）
        String bits32 = String.format("%32s", Integer.toBinaryString(instrWord)).replace(' ', '0');

        LoongArchXrayGuiFields xrayGui = LoongArchXrayGuiFields.compute(instrWord, stmtAtPc);

        String assemblyText = "";
        try {
            if (stmtAtPc != null) {
                String s = stmtAtPc.getPrintableBasicAssemblyStatement();
                if (s != null) {
                    assemblyText = s.trim();
                }
            }
            if (assemblyText.isEmpty()) {
                ProgramStatement ps = new ProgramStatement(instrWord, instrAddr);
                String s = ps.getPrintableBasicAssemblyStatement();
                if (s != null) {
                    assemblyText = s.trim();
                }
            }
        } catch (Exception ignored) {
            // leave assemblyText empty
        }

        String runState = (menuState == FileStatus.RUNNING) ? "running" : "paused";

        // Return pc and word value as hex strings for better precision and readability
        String json = "{\"pc\":\"" + pcHex + "\",\"pcRaw\":" + pc +
                ",\"value\":\"" + instrHex + "\",\"valueRaw\":" + instrWord +
                ",\"bits32\":\"" + bits32 + "\"" +
                ",\"assembly\":\"" + escapeJson(assemblyText) + "\"" +
                ",\"xrayGui\":{" + xrayGuiToJson(xrayGui) + "}" +
                ",\"runState\":\"" + escapeJson(runState) + "\"}";
        sendJson(ex, 200, json);
    }

    /** 将 {@link LoongArchXrayGuiFields} 序列化为 JSON 对象体（不含外层花括号） */
    private static String xrayGuiToJson(LoongArchXrayGuiFields f) {
        StringBuilder sb = new StringBuilder();
        sb.append("\"format\":\"").append(escapeJson(f.format)).append("\",");
        sb.append("\"bits32\":\"").append(f.bits32).append("\",");
        sb.append("\"opcode\":\"").append(escapeJson(f.opcode)).append("\",");
        sb.append("\"rj\":\"").append(escapeJson(f.rj)).append("\",");
        sb.append("\"rd\":\"").append(escapeJson(f.rd)).append("\",");
        sb.append("\"immediate\":\"").append(escapeJson(f.immediate)).append("\",");
        sb.append("\"immediateFieldLabel\":\"").append(escapeJson(f.immediateFieldLabel)).append("\",");
        sb.append("\"segments\":[");
        for (int i = 0; i < f.segments.size(); i++) {
            LoongArchXrayGuiFields.Segment s = f.segments.get(i);
            if (i > 0) {
                sb.append(',');
            }
            sb.append("{\"label\":\"").append(escapeJson(s.label)).append("\",");
            sb.append("\"start\":").append(s.start).append(",\"len\":").append(s.len).append(',');
            sb.append("\"colorKey\":\"").append(escapeJson(s.colorKey)).append("\"}");
        }
        sb.append(']');
        return sb.toString();
    }

    /**
     * GET /api/tools/loongarch-xray/fields?hex=XXXXXXXX
     * 返回与桌面 LoongArch X-Ray 相同的字段 01 串及分段信息（不依赖当前 PC）。
     */
    private static void handleLoongArchXrayFields(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "GET required");
            return;
        }
        String q = ex.getRequestURI().getQuery();
        String hex = null;
        if (q != null) {
            for (String p : q.split("&")) {
                int eq = p.indexOf('=');
                if (eq > 0 && "hex".equals(p.substring(0, eq))) {
                    hex = URLDecoder.decode(p.substring(eq + 1), UTF8);
                    break;
                }
            }
        }
        if (hex == null || hex.isBlank()) {
            sendError(ex, 400, "Missing hex parameter");
            return;
        }
        hex = hex.replace("0x", "").trim();
        if (hex.length() > 8) {
            sendError(ex, 400, "Invalid hex");
            return;
        }
        int word;
        try {
            word = (int) Long.parseLong(hex, 16);
        } catch (NumberFormatException e) {
            sendError(ex, 400, "Invalid hex");
            return;
        }
        LoongArchXrayGuiFields f = LoongArchXrayGuiFields.computeFromWordOnly(word);
        String assembly = "";
        try {
            ProgramStatement ps = new ProgramStatement(word, 0L);
            String s = ps.getPrintableBasicAssemblyStatement();
            if (s != null) {
                assembly = s.trim();
            }
        } catch (Exception ignored) {
            // leave assembly empty
        }
        sendJson(ex, 200, "{" + xrayGuiToJson(f) + ",\"assembly\":\"" + escapeJson(assembly) + "\"}");
    }

    // Text Segment view: corresponds to TextSegmentWindow.setupTable()
    private static void handleExecuteText(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "GET required");
            return;
        }
        if (Globals.program == null) {
            sendJson(ex, 200, "{\"rows\":[]}");
            return;
        }
        int addressBase = Globals.getGui() != null
                ? Globals.getGui().getMainPane().getExecutePane().getAddressDisplayBase()
                : NumberDisplayBaseChooser.getBase(true);

        java.util.List<String> rows = new ArrayList<>();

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
            java.util.List<ProgramStatement> list = Globals.program.getMachineList();
            if (list != null && !list.isEmpty()) {
                for (ProgramStatement st : list) {
                    if (st == null) continue;
                    long addr = st.getAddress();
                    String addrStr = NumberDisplayBaseChooser.formatUnsignedInteger(addr, addressBase);
                    String codeStr = NumberDisplayBaseChooser.formatNumber(st.getBinaryStatement(), 16);
                    String basic = st.getPrintableBasicAssemblyStatement();
                    String source = st.getSource();
                    boolean bp = bpMap.containsKey(addr) && bpMap.get(addr);
                    rows.add("{\"address\":\"" + escapeJson(addrStr) + "\",\"addr\":" + addr
                            + ",\"code\":\"" + escapeJson(codeStr) + "\",\"basic\":\"" + escapeJson(basic)
                            + "\",\"source\":\"" + escapeJson(source) + "\",\"breakpoint\":" + bp + "}");
                }
                usedMachineList = true;
                if (!textDebugLogged) {
                    System.out.println("[ApiServer] handleExecuteText: used machineList, rows=" + rows.size());
                }
            }
        } catch (Exception e) {
            if (!textDebugLogged) {
                System.out.println("[ApiServer] handleExecuteText: machineList failed - " + e);
            }
        }

        if (!usedMachineList) {
            try {
                long addr = Memory.textBaseAddress;
                long limit = Memory.textLimitAddress;
                final int step = Memory.WORD_LENGTH_BYTES;
                for (; addr >= 0 && addr < limit; addr += step) {
                    ProgramStatement st = null;
                    try {
                        st = Globals.memory.getStatement((int) addr);
                    } catch (Exception ignored) { }
                    if (st == null) continue;
                    String addrStr = NumberDisplayBaseChooser.formatUnsignedInteger(addr, addressBase);
                    String codeStr = NumberDisplayBaseChooser.formatNumber(st.getBinaryStatement(), 16);
                    String basic = st.getPrintableBasicAssemblyStatement();
                    String source = st.getSource();
                    boolean bp = bpMap.containsKey(addr) && bpMap.get(addr);
                    rows.add("{\"address\":\"" + escapeJson(addrStr) + "\",\"addr\":" + addr
                            + ",\"code\":\"" + escapeJson(codeStr) + "\",\"basic\":\"" + escapeJson(basic)
                            + "\",\"source\":\"" + escapeJson(source) + "\",\"breakpoint\":" + bp + "}");
                }
                if (!textDebugLogged) {
                    System.out.println("[ApiServer] handleExecuteText: scanned text segment, rows=" + rows.size());
                }
            } catch (Exception e) {
                if (!textDebugLogged) {
                    System.out.println("[ApiServer] handleExecuteText: scan failed - " + e);
                }
            }
        }
        String json = "{\"rows\":[" + String.join(",", rows) + "]}";
        // 编译信息 2：JSON 打包结果与内容，只打印一次
        if (!textDebugLogged) {
            System.out.println("[ApiServer] handleExecuteText: JSON packed, length=" + json.length());
            System.out.println("[ApiServer] handleExecuteText JSON = " + json);
            textDebugLogged = true;
        }
        sendJson(ex, 200, json);
    }

    /**
     * Labels 视图：与执行快照中的 {@code labels} 字段同源规则（PRD FR-12），禁止在此处单独拼进程级静态表。
     */
    private static void handleExecuteLabels(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "GET required");
            return;
        }
        sendJson(ex, 200, WebExecuteSnapshot.buildExecuteLabelsJsonDocument());
    }

    // Data Segment view: 可浏览不同段并上下翻页
    private static void handleExecuteData(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "GET required");
            return;
        }
        if (Globals.memory == null) {
            sendJson(ex, 200, "{\"rows\":[]}");
            return;
        }

        // 解析查询参数：segment（数据段类型）、offsetRows（行偏移）、rows（每页行数，可选）
        String segment = "data";
        int offsetRows = 0;
        int rowsCount = DATA_SEGMENT_ROWS_PER_PAGE_DEFAULT;
        String query = ex.getRequestURI().getRawQuery();
        if (query != null) {
            String[] parts = query.split("&");
            for (String p : parts) {
                int eq = p.indexOf('=');
                if (eq <= 0) continue;
                String key = p.substring(0, eq);
                String val = p.substring(eq + 1);
                if ("segment".equals(key)) {
                    segment = URLDecoder.decode(val, StandardCharsets.UTF_8);
                } else if ("offsetRows".equals(key)) {
                    try {
                        offsetRows = Integer.parseInt(URLDecoder.decode(val, StandardCharsets.UTF_8));
                        if (offsetRows < 0) offsetRows = 0;
                    } catch (NumberFormatException ignored) { }
                } else if ("rows".equals(key)) {
                    try {
                        int r = Integer.parseInt(URLDecoder.decode(val, StandardCharsets.UTF_8));
                        rowsCount = Math.max(1, Math.min(32, r));
                    } catch (NumberFormatException ignored) {
                        rowsCount = DATA_SEGMENT_ROWS_PER_PAGE_DEFAULT;
                    }
                }
            }
        }

        int valueBase = NumberDisplayBaseChooser.getBase(Globals.getSettings().getDisplayValuesInHex());

        // 与 DataSegmentWindow / 快照一致：桌面若已切换数据段视图，则覆盖查询参数
        segment = WebExecuteSnapshot.effectiveDataSegmentForRequest(segment);
        offsetRows = WebExecuteSnapshot.effectiveDataOffsetRowsForRequest(offsetRows);

        // 与 DataSegmentWindow 行列结构对齐：VALUES_PER_ROW=8, BYTES_PER_VALUE=4, BYTES_PER_ROW=32
        final int bytesPerRow = DATA_SEGMENT_BYTES_PER_ROW;

        long base;
        switch (segment) {
            case "extern":
                base = Memory.externBaseAddress;
                break;
            case "heap":
                base = Memory.heapBaseAddress;
                break;
            case "stack":
                long sp = RegisterFile64.getValue(RegisterFile64.STACK_POINTER_REGISTER);
                // 对齐到一整块的起始位置
                long chunkSize = (long) rowsCount * bytesPerRow;
                base = sp - (sp % chunkSize);
                break;
            case "text":
                base = Memory.textBaseAddress;
                break;
            case "kdata":
                base = Memory.kernelDataBaseAddress;
                break;
            case "mmio":
                base = Memory.memoryMapBaseAddress;
                break;
            case "data":
            default:
                base = Memory.dataBaseAddress;
                break;
        }

        // 根据偏移行数向前滚动
        base = base + (long) offsetRows * bytesPerRow;
        java.util.List<String> rows = new ArrayList<>();
        for (int r = 0; r < rowsCount; r++) {
            long rowAddr = base + (long) r * bytesPerRow;
            String addrStr = NumberDisplayBaseChooser.formatUnsignedInteger(rowAddr, valueBase);
            java.util.List<String> cells = new ArrayList<>();
            for (int i = 0; i < bytesPerRow; i += 4) {
                long wordAddr = rowAddr + i;
                int word = WebExecuteSnapshot.wordValueForExecuteDataView(wordAddr);
                String value = NumberDisplayBaseChooser.formatNumber(word, valueBase);
                cells.add("\"" + escapeJson(value) + "\"");
            }
            rows.add("{\"address\":\"" + escapeJson(addrStr) + "\",\"values\":[" + String.join(",", cells) + "]}");
        }
        String json = "{\"rows\":[" + String.join(",", rows) + "]}";
        sendJson(ex, 200, json);
    }

    // 最近一次内存写入信息（用于 Web 前端自动跳转到发生变化的地址并高亮）
    // 返回 segment、offsetRows，前端据此切换 Data Segment 段/页并高亮 addressRaw 对应单元
    private static void handleLastMemoryWrite(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "GET required");
            return;
        }
        long addr = lars.GuiHighlightMirror.lastMemoryAccessAddress;
        int len = lars.GuiHighlightMirror.lastMemoryAccessLength > 0
                ? lars.GuiHighlightMirror.lastMemoryAccessLength
                : Memory.lastWriteLength;
        if (len <= 0 && addr >= 0) {
            len = Memory.WORD_LENGTH_BYTES;
        }
        int base = NumberDisplayBaseChooser.getBase(Globals.getSettings().getDisplayValuesInHex());
        String addrStr = NumberDisplayBaseChooser.formatUnsignedInteger(addr, base);

        String segment = "data";
        int offsetRows = 0;
        final long chunkSize = (long) DATA_SEGMENT_ROWS_PER_PAGE_DEFAULT * DATA_SEGMENT_BYTES_PER_ROW;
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

        String access = (lars.GuiHighlightMirror.lastMemoryAccessType == lars.loongarch.hardware.AccessNotice.WRITE)
                ? "write" : "read";
        String json = "{\"addressRaw\":" + addr + ",\"address\":\"" + escapeJson(addrStr) + "\",\"length\":" + len
                + ",\"segment\":\"" + escapeJson(segment) + "\",\"offsetRows\":" + offsetRows
                + ",\"access\":\"" + access + "\"}";
        sendJson(ex, 200, json);
    }

    // --------- Instruction Counter / Statistics ---------
    // PRD FR-10：实例存放在 WebExecutionSessionTools，禁止进程级单例与全局 connected 标志

    private static void resetInstructionCounterTool() {
        InstructionCounter ic = requireSessionTools().getInstructionCounterIfPresent();
        if (ic == null || !ic.isToolConnected()) {
            return;
        }
        runOnEDTAndWait(() -> {
            try {
                Method m = InstructionCounter.class.getDeclaredMethod("reset");
                m.setAccessible(true);
                m.invoke(ic);
            } catch (Exception ignored) {
                // ignore
            }
        });
    }

    private static void resetInstructionStatsTool() {
        InstructionStatistics is = requireSessionTools().getInstructionStatisticsIfPresent();
        if (is == null || !is.isToolConnected()) {
            return;
        }
        runOnEDTAndWait(() -> {
            try {
                Method m = InstructionStatistics.class.getDeclaredMethod("reset");
                m.setAccessible(true);
                m.invoke(is);
            } catch (Exception ignored) {
                // ignore
            }
        });
    }

    private static void handleInstructionCounterConnect(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        runOnEDTAndWait(() -> {
            InstructionCounter ic = requireSessionTools().getOrCreateInstructionCounter();
            if (!ic.isToolConnected()) {
                ic.connectTool();
            }
        });
        sendJson(ex, 200, "{\"status\":\"connected\"}");
    }

    private static void handleInstructionCounterDisconnect(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        runOnEDTAndWait(() -> {
            InstructionCounter ic = requireSessionTools().getInstructionCounterIfPresent();
            if (ic != null && ic.isToolConnected()) {
                ic.disconnectTool();
            }
        });
        sendJson(ex, 200, "{\"status\":\"disconnected\"}");
    }

    private static void handleInstructionStatsConnect(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        runOnEDTAndWait(() -> {
            InstructionStatistics inst = requireSessionTools().getOrCreateInstructionStatistics();
            if (!inst.isToolConnected()) {
                inst.connectTool();
            }
        });
        sendJson(ex, 200, "{\"status\":\"connected\"}");
    }

    private static void handleInstructionStatsDisconnect(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        runOnEDTAndWait(() -> {
            InstructionStatistics inst = requireSessionTools().getInstructionStatisticsIfPresent();
            if (inst != null && inst.isToolConnected()) {
                inst.disconnectTool();
            }
        });
        sendJson(ex, 200, "{\"status\":\"disconnected\"}");
    }

    private static void handleExecuteInstructionCounts(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "GET required");
            return;
        }

        int total = 0;
        int[] vals = new int[12];

        InstructionCounter icSnap = requireSessionTools().getInstructionCounterIfPresent();
        if (icSnap != null && icSnap.isToolConnected()) {
            try {
                Object c = getFieldRecursive(icSnap, "counter");
                if (c instanceof Number) total = ((Number) c).intValue();
                Object istc = getFieldRecursive(icSnap, "istc");
                if (istc != null && istc.getClass().isArray()) {
                    int n = Math.min(12, Array.getLength(istc));
                    for (int i = 0; i < n; i++) {
                        Object row = Array.get(istc, i);
                        Object v = getFieldRecursive(row, "counterType");
                        if (v instanceof Number) vals[i] = ((Number) v).intValue();
                    }
                }
            } catch (Exception ignored) {
                // ignore
            }
        }

        String json = "{"
                + "\"total\":" + total + ","
                + "\"TWO_R_TYPE\":" + vals[0] + ","
                + "\"THREE_R_TYPE\":" + vals[1] + ","
                + "\"FOUR_R_TYPE\":" + vals[2] + ","
                + "\"TWO_R_I8_TYPE\":" + vals[3] + ","
                + "\"TWO_R_I12_TYPE\":" + vals[4] + ","
                + "\"TWO_R_I14_TYPE\":" + vals[5] + ","
                + "\"TWO_R_I16_TYPE\":" + vals[6] + ","
                + "\"JUMP_TYPE\":" + vals[7] + ","
                + "\"ONE_R_I21_TYPE\":" + vals[8] + ","
                + "\"ONE_R_I20_TYPE\":" + vals[9] + ","
                + "\"I26_TYPE\":" + vals[10] + ","
                + "\"SYSCALL\":" + vals[11]
                + "}";
        sendJson(ex, 200, json);
    }

    private static void handleExecuteInstructionCountsReset(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        resetInstructionCounterTool();
        sendJson(ex, 200, "{\"status\":\"reset\"}");
    }

    private static void handleExecuteInstructionStats(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "GET required");
            return;
        }

        int[] vals = new int[5];

        InstructionStatistics isSnap = requireSessionTools().getInstructionStatisticsIfPresent();
        if (isSnap != null && isSnap.isToolConnected()) {
            try {
                Object counters = getFieldRecursive(isSnap, "m_counters");
                if (counters != null && counters.getClass().isArray()) {
                    int n = Math.min(5, Array.getLength(counters));
                    for (int i = 0; i < n; i++) {
                        Object v = Array.get(counters, i);
                        if (v instanceof Number) vals[i] = ((Number) v).intValue();
                    }
                }
            } catch (Exception ignored) {
                // ignore
            }
        }

        String json = "{"
                + "\"ALU\":" + vals[0] + ","
                + "\"Jump\":" + vals[1] + ","
                + "\"Branch\":" + vals[2] + ","
                + "\"Memory\":" + vals[3] + ","
                + "\"Other\":" + vals[4]
                + "}";
        sendJson(ex, 200, json);
    }

    private static void handleExecuteInstructionStatsReset(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        resetInstructionStatsTool();
        sendJson(ex, 200, "{\"status\":\"reset\"}");
    }

    // --------- MMIO / Memory access for web tools ---------
    /**
     * GET /api/memory/read?address=0xffff0014&size=byte
     *
     * size: "byte" (1), "half" (2), or "word" (4, default)
     * Response: { "address": "...", "value": <int> }
     */
    private static void handleMemoryRead(HttpExchange ex) throws IOException {
        System.out.println("[DEBUG] handleMemoryRead called: " + ex.getRequestURI());
        if (handleOptions(ex)) return;
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "GET required");
            return;
        }

        if (Globals.memory == null) {
            System.out.println("[DEBUG] memory is null!");
            sendError(ex, 500, "memory not initialized");
            return;
        }

        String addressStr = getQueryParam(ex, "address");
        if (addressStr == null || addressStr.isBlank()) {
            sendError(ex, 400, "address is required");
            return;
        }

        long addr;
        try {
            addr = parseAddressToLong(addressStr);
            System.out.println("[DEBUG] parsed address: " + addressStr + " -> 0x" + Long.toHexString(addr) + " (" + addr + ")");
        } catch (Exception e) {
            System.out.println("[DEBUG] address parse error: " + e.getMessage());
            sendError(ex, 400, "invalid address: " + e.getMessage());
            return;
        }

        String sizeParam = getQueryParam(ex, "size");
        int size = 4;
        long mmioOffset = addr - Memory.memoryMapBaseAddress;
        boolean isMmio = addr >= Memory.memoryMapBaseAddress && addr < Memory.memoryMapLimitAddress;
        if (sizeParam != null) {
            String s = sizeParam.toLowerCase();
            if (s.equals("byte") || s.equals("1")) size = 1;
            else if (s.equals("half") || s.equals("halfword") || s.equals("2")) size = 2;
            else if (s.equals("word") || s.equals("4")) size = 4;
        } else if (isMmio) {
            size = 1;
        }
        System.out.println("[DEBUG] sizeParam=" + sizeParam + " size=" + size);

        int value;
        synchronized (Globals.memoryAndRegistersLock) {
            try {
                if (mmioOffset == 0x14 && size == 1) {
                    int rowValue = Globals.memory.getByte(Memory.memoryMapBaseAddress + 0x12);
                    value = DigitalLabSim.getHexKeyValueForRow(rowValue);
                    System.out.println("[DEBUG] memory/read keyboard: row=0x" + Integer.toHexString(rowValue) + " value=0x" + Integer.toHexString(value));
                } else if (size == 1) {
                    value = Globals.memory.getByte(addr);
                    System.out.println("[DEBUG] memory/read byte success: addr=0x" + Long.toHexString(addr) + " value=" + value);
                } else if (size == 2) {
                    value = Globals.memory.getHalf(addr);
                    System.out.println("[DEBUG] memory/read half success: addr=0x" + Long.toHexString(addr) + " value=" + value);
                } else {
                    value = WebExecuteSnapshot.wordValueForExecuteDataView(addr);
                    System.out.println("[DEBUG] memory/read word success: addr=0x" + Long.toHexString(addr) + " value=" + value);
                }
            } catch (Exception e) {
                System.out.println("[DEBUG] memory/read ERROR: addr=0x" + Long.toHexString(addr) + " size=" + size + " error=" + e.getMessage());
                e.printStackTrace();
                sendError(ex, 400, "read failed: " + e.getMessage());
                return;
            }
        }

        System.out.println("[DEBUG] sending response: value=" + value);
        String json = "{\"address\":\"" + escapeJson(addressStr) + "\",\"value\":" + value + "}";
        sendJson(ex, 200, json);
    }

    /**
     * POST /api/memory/write
     * Body: { "address": "0xffff0010", "value": 123, "size": "byte" }
     *
     * size: "byte" (1), "half" (2), or "word" (4, default)
     * Response: { "status":"ok", "oldValue": <int>, "value": <int> }
     */
    private static void handleMemoryWrite(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }

        if (Globals.memory == null) {
            sendError(ex, 500, "memory not initialized");
            return;
        }

        String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        String addressStr = extractJsonStringField(body, "address");
        Integer valueObj = extractJsonIntField(body, "value", null);
        String sizeParam = extractJsonStringField(body, "size");

        if (addressStr == null || addressStr.isBlank() || valueObj == null) {
            sendError(ex, 400, "Missing address/value");
            return;
        }

        long addr;
        try {
            addr = parseAddressToLong(addressStr);
        } catch (Exception e) {
            sendError(ex, 400, "invalid address: " + e.getMessage());
            return;
        }

        int size = 4;
        boolean isMmio = addr >= Memory.memoryMapBaseAddress && addr < Memory.memoryMapLimitAddress;
        if (sizeParam != null) {
            String s = sizeParam.toLowerCase();
            if (s.equals("byte") || s.equals("1")) size = 1;
            else if (s.equals("half") || s.equals("halfword") || s.equals("2")) size = 2;
            else if (s.equals("word") || s.equals("4")) size = 4;
        } else if (isMmio) {
            size = 1;
        }

        int oldValue;
        synchronized (Globals.memoryAndRegistersLock) {
            try {
                if (size == 1) {
                    oldValue = Globals.memory.setByte(addr, valueObj);
                } else if (size == 2) {
                    oldValue = Globals.memory.setHalf(addr, valueObj);
                } else {
                    oldValue = Globals.memory.setRawWord(addr, valueObj);
                }
            } catch (Exception e) {
                sendError(ex, 400, "write failed: " + e.getMessage());
                return;
            }
        }

        String json = "{\"status\":\"ok\",\"oldValue\":" + oldValue + ",\"value\":" + valueObj + "}";
        sendJson(ex, 200, json);
    }

    private static long parseAddressToLong(String addressStr) {
        String s = addressStr == null ? "" : addressStr.trim();
        long v = Long.decode(s);
        return v & 0xFFFFFFFFL;
    }
    // --------- Registers ---------

    // Integer registers (RegistersWindow)
    private static void handleRegisters(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "GET required");
            return;
        }
        int valueBase = NumberDisplayBaseChooser.getBase(Globals.getSettings().getDisplayValuesInHex());
        Register64[] regs = RegisterFile64.getRegisters();
        List<String> entries = new ArrayList<>();
        // 通用寄存器 $r0..$r31
        for (int i = 0; i < RegisterFile64.REGISTER_NUM; i++) {
            String name = regs[i].getName();
            String value = NumberDisplayBaseChooser.formatNumber(regs[i].getValue(), valueBase);
            entries.add("{\"name\":\"" + escapeJson(name) + "\",\"number\":" + i + ",\"value\":\"" + escapeJson(value) + "\"}");
        }
        // 追加 PC
        String pcValue = NumberDisplayBaseChooser.formatUnsignedInteger(RegisterFile64.getProgramCounter(), valueBase);
        entries.add("{\"name\":\"pc\",\"number\":\"\",\"value\":\"" + escapeJson(pcValue) + "\"}");
        // 追加 StableCountHigh / StableCountLow，与桌面版 RegistersWindow 一致
        String schValue = NumberDisplayBaseChooser.formatNumber(RegisterFile64.getStableCounterHighRegister().getValue(), valueBase);
        String sclValue = NumberDisplayBaseChooser.formatNumber(RegisterFile64.getStableCounterLowRegister().getValue(), valueBase);
        entries.add("{\"name\":\"StableCountHigh\",\"number\":35,\"value\":\"" + escapeJson(schValue) + "\"}");
        entries.add("{\"name\":\"StableCountLow\",\"number\":36,\"value\":\"" + escapeJson(sclValue) + "\"}");

        String json = "{\"registers\":[" + String.join(",", entries) + "]}";
        sendJson(ex, 200, json);
    }

    // Floating Registers: Coprocessor1Window (f0..f31)
    private static void handleRegistersFloat(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "GET required");
            return;
        }
        int valueBase = NumberDisplayBaseChooser.getBase(Globals.getSettings().getDisplayValuesInHex());
        FloatingRegister[] regs = Coprocessor1.getRegisters();
        List<String> entries = new ArrayList<>();
        for (int i = 0; i < regs.length; i++) {
            String name = regs[i].getName();              // "$f0" .. "$f31"
            long raw = regs[i].getValue();
            String value = NumberDisplayBaseChooser.formatDoubleNumber(raw, valueBase);
            String hexValue = "0x" + String.format("%08X", (int) raw);
            entries.add("{\"name\":\"" + escapeJson(name) + "\",\"number\":" + regs[i].getNumber()
                    + ",\"value\":\"" + escapeJson(value) + "\",\"hexValue\":\"" + hexValue + "\"}");
        }
        String json = "{\"registers\":[" + String.join(",", entries) + "]}";
        sendJson(ex, 200, json);
    }

    private static void handleRegistersFloatReset(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        runOnEDTAndWait(() -> {
            synchronized (Globals.memoryAndRegistersLock) {
                Coprocessor1.resetRegisters();
                Coprocessor1.clearConditionFlags();
                if (Globals.getGui() != null) {
                    try {
                        Globals.getGui().getRegistersPane().getCoprocessor1Window().updateRegisters();
                    } catch (Exception ignore) {}
                }
            }
        });
        sendJson(ex, 200, "{\"status\":\"reset\"}");
    }

    // Control States Registers: Coprocessor0Window (BADV, ESTAT, ERA, FCSR0..3)
    private static void handleRegistersControl(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "GET required");
            return;
        }
        int valueBase = NumberDisplayBaseChooser.getBase(Globals.getSettings().getDisplayValuesInHex());
        Register64[] regs = Coprocessor0.getRegisters();
        List<String> entries = new ArrayList<>();
        for (Register64 r : regs) {
            if (r == null) continue;
            String name = r.getName(); // "$7 (BADV)", "$5 (ESTAT)", "$6 (ERA)", "FCSR0".. "FCSR3"
            String value = NumberDisplayBaseChooser.formatNumber(r.getValue(), valueBase);
            entries.add("{\"name\":\"" + escapeJson(name) + "\",\"number\":" + r.getNumber() + ",\"value\":\"" + escapeJson(value) + "\"}");
        }
        String json = "{\"registers\":[" + String.join(",", entries) + "]}";
        sendJson(ex, 200, json);
    }

    private static void handleRegistersWrite(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Integer number = extractJsonIntField(body, "number", null);
        String valueStr = extractJsonStringField(body, "value");
        if (number == null || valueStr == null) {
            sendError(ex, 400, "Missing number/value");
            return;
        }
        if (number == 0) {
            sendError(ex, 400, "Register not editable");
            return;
        }
        long val;
        try {
            val = lars.util.Binary.stringToLong(valueStr);
        } catch (NumberFormatException nfe) {
            sendError(ex, 400, "INVALID");
            return;
        }
        int valueBase = NumberDisplayBaseChooser.getBase(Globals.getSettings().getDisplayValuesInHex());
        synchronized (Globals.memoryAndRegistersLock) {
            RegisterFile64.updateRegister(number, val);
        }
        String formatted = NumberDisplayBaseChooser.formatNumber(val, valueBase);
        sendJson(ex, 200, "{\"status\":\"ok\",\"value\":\"" + escapeJson(formatted) + "\"}");
    }

    private static void handleRegistersFloatWrite(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Integer number = extractJsonIntField(body, "number", null);
        String valueStr = extractJsonStringField(body, "value");
        if (number == null || valueStr == null) {
            sendError(ex, 400, "Missing number/value");
            return;
        }
        if (number < 0 || number >= 32) {
            sendError(ex, 400, "Invalid register number");
            return;
        }
        int valueBase = NumberDisplayBaseChooser.getBase(Globals.getSettings().getDisplayValuesInHex());
        if (lars.util.Binary.isHex(valueStr)) {
            long iVal;
            try {
                iVal = lars.util.Binary.stringToInt(valueStr);
            } catch (NumberFormatException nfe) {
                sendError(ex, 400, "INVALID");
                return;
            }
            synchronized (Globals.memoryAndRegistersLock) {
                Coprocessor1.updateRegisterDouble(number, iVal);
            }
            String formatted = NumberDisplayBaseChooser.formatDoubleNumber(iVal, valueBase);
            sendJson(ex, 200, "{\"status\":\"ok\",\"value\":\"" + escapeJson(formatted) + "\"}");
        } else {
            double dVal;
            try {
                dVal = Double.parseDouble(valueStr);
            } catch (NumberFormatException nfe) {
                sendError(ex, 400, "INVALID");
                return;
            }
            synchronized (Globals.memoryAndRegistersLock) {
                try {
                    Coprocessor1.setRegisterPairToDouble(number, dVal);
                } catch (Exception e) {
                    sendError(ex, 400, "INVALID");
                    return;
                }
            }
            String formatted = NumberDisplayBaseChooser.formatNumber(dVal, valueBase);
            sendJson(ex, 200, "{\"status\":\"ok\",\"value\":\"" + escapeJson(formatted) + "\"}");
        }
    }

    private static void handleRegistersControlWrite(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Integer number = extractJsonIntField(body, "number", null);
        String valueStr = extractJsonStringField(body, "value");
        if (number == null || valueStr == null) {
            sendError(ex, 400, "Missing number/value");
            return;
        }
        int val;
        try {
            val = lars.util.Binary.stringToInt(valueStr);
        } catch (NumberFormatException nfe) {
            sendError(ex, 400, "INVALID");
            return;
        }
        int valueBase = NumberDisplayBaseChooser.getBase(Globals.getSettings().getDisplayValuesInHex());
        synchronized (Globals.memoryAndRegistersLock) {
            Coprocessor0.updateRegister(number, val);
        }
        String formatted = NumberDisplayBaseChooser.formatNumber(val, valueBase);
        sendJson(ex, 200, "{\"status\":\"ok\",\"value\":\"" + escapeJson(formatted) + "\"}");
    }

    // --------- Tools APIs ---------

    private static void handleBhtConnect(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        final WebExecutionSessionTools tools = requireSessionTools();
        runOnEDT(() -> {
            BHTSimulator sim = tools.getOrCreateBhtSimulator();
            if (!sim.isToolConnected()) {
                sim.connectTool();
            }
        });
        sendJson(ex, 200, "{\"status\":\"connected\"}");
    }

    private static void handleBhtDisconnect(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        final WebExecutionSessionTools tools = requireSessionTools();
        runOnEDT(() -> {
            BHTSimulator sim = tools.getOrCreateBhtSimulator();
            if (sim.isToolConnected()) {
                sim.disconnectTool();
            }
        });
        sendJson(ex, 200, "{\"status\":\"disconnected\"}");
    }

    private static void handleBhtReset(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        final WebExecutionSessionTools tools = requireSessionTools();
        runOnEDT(() -> {
            BHTSimulator sim = tools.getOrCreateBhtSimulator();
            sim.forceReset();
        });
        sendJson(ex, 200, "{\"status\":\"reset\"}");
    }

    private static void handleBhtConfig(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        String entriesStr = getQueryParam(ex, "entries");
        String historyStr = getQueryParam(ex, "history");
        String initValStr = getQueryParam(ex, "initVal");

        final WebExecutionSessionTools tools = requireSessionTools();
        runOnEDT(() -> {
            BHTSimulator sim = tools.getOrCreateBhtSimulator();
            if (entriesStr != null) {
                sim.getGui().getCbBHTentries().setSelectedItem(Integer.parseInt(entriesStr));
            }
            if (historyStr != null) {
                sim.getGui().getCbBHThistory().setSelectedItem(Integer.parseInt(historyStr));
            }
            if (initValStr != null) {
                sim.getGui().getCbBHTinitVal().setSelectedItem(Boolean.parseBoolean(initValStr) ? "Take Branch" : "Do Not Take Branch");
            }
            sim.forceReset(); // configuration change requires reset
        });
        sendJson(ex, 200, "{\"status\":\"configured\"}");
    }

    private static void handleBhtState(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "GET required");
            return;
        }

        BHTSimulator sim = requireSessionTools().getOrCreateBhtSimulator();
        BHTableModel model = sim.getModel();

        StringBuilder sb = new StringBuilder();
        sb.append("{\"entries\":[");
        int rowCount = model.getRowCount();
        for (int i = 0; i < rowCount; i++) {
            if (i > 0) sb.append(",");
            sb.append("{");
            sb.append("\"index\":").append(model.getValueAt(i, 0)).append(",");
            sb.append("\"history\":\"").append(escapeJson(model.getValueAt(i, 1).toString())).append("\",");
            sb.append("\"prediction\":\"").append(escapeJson(model.getValueAt(i, 2).toString())).append("\",");
            sb.append("\"correct\":").append(model.getValueAt(i, 3)).append(",");
            sb.append("\"incorrect\":").append(model.getValueAt(i, 4)).append(",");
            sb.append("\"precision\":").append(model.getValueAt(i, 5));
            sb.append("}");
        }
        sb.append("],");

        String instruction = sim.getGui().getTfInstruction().getText();
        String address = sim.getGui().getTfAddress().getText();
        String index = sim.getGui().getTfIndex().getText();
        String log = sim.getGui().getTaLog().getText();
        boolean connected = sim.isToolConnected();

        sb.append("\"instruction\":\"").append(escapeJson(instruction)).append("\",");
        sb.append("\"address\":\"").append(escapeJson(address)).append("\",");
        sb.append("\"index\":\"").append(escapeJson(index)).append("\",");
        sb.append("\"log\":\"").append(escapeJson(log)).append("\",");
        sb.append("\"connected\":").append(connected);
        sb.append("}");

        sendJson(ex, 200, sb.toString());
    }

    // --------- Bitmap Display APIs ---------

    private static void handleBitmapConnect(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        final WebExecutionSessionTools tools = requireSessionTools();
        runOnEDT(() -> {
            BitmapDisplay sim = tools.getOrCreateBitmapDisplay();
            if (!sim.isToolConnected()) {
                sim.connectTool();
            }
        });
        sendJson(ex, 200, "{\"status\":\"connected\"}");
    }

    private static void handleBitmapDisconnect(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        final WebExecutionSessionTools tools = requireSessionTools();
        runOnEDT(() -> {
            BitmapDisplay sim = tools.getOrCreateBitmapDisplay();
            if (sim.isToolConnected()) {
                sim.disconnectTool();
            }
        });
        sendJson(ex, 200, "{\"status\":\"disconnected\"}");
    }

    private static void handleBitmapReset(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        final WebExecutionSessionTools tools = requireSessionTools();
        runOnEDT(() -> {
            BitmapDisplay sim = tools.getOrCreateBitmapDisplay();
            sim.forceReset();
        });
        sendJson(ex, 200, "{\"status\":\"reset\"}");
    }

    private static void handleBitmapConfig(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        String uw = getQueryParam(ex, "unitWidth");
        String uh = getQueryParam(ex, "unitHeight");
        String dw = getQueryParam(ex, "displayWidth");
        String dh = getQueryParam(ex, "displayHeight");
        String baseAddr = getQueryParam(ex, "baseAddress");

        final WebExecutionSessionTools tools = requireSessionTools();
        runOnEDT(() -> {
            BitmapDisplay sim = tools.getOrCreateBitmapDisplay();
            if (uw != null) sim.getVisualizationUnitPixelWidthSelector().setSelectedItem(uw);
            if (uh != null) sim.getVisualizationUnitPixelHeightSelector().setSelectedItem(uh);
            if (dw != null) sim.getVisualizationPixelWidthSelector().setSelectedItem(dw);
            if (dh != null) sim.getVisualizationPixelHeightSelector().setSelectedItem(dh);
            if (baseAddr != null) {
                // Find matching choice string for base address
                String[] choices = sim.getDisplayBaseAddressChoices();
                if (choices != null) {
                    for (String choice : choices) {
                        if (choice != null && choice.startsWith(baseAddr)) {
                            sim.getDisplayBaseAddressSelector().setSelectedItem(choice);
                            break;
                        }
                    }
                }
            }
        });
        sendJson(ex, 200, "{\"status\":\"configured\"}");
    }

    private static void handleBitmapState(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "GET required");
            return;
        }

        BitmapDisplay sim = requireSessionTools().getOrCreateBitmapDisplay();
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        sb.append("\"connected\":").append(sim.isToolConnected()).append(",");

        Object gridObj = sim.getGrid();
        if (gridObj != null) {
            // Need to use reflection or the methods we exposed
            int rows = sim.getGrid().getRows();
            int cols = sim.getGrid().getColumns();
            sb.append("\"rows\":").append(rows).append(",");
            sb.append("\"columns\":").append(cols).append(",");
            sb.append("\"pixels\":[");
            boolean first = true;
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    Color color = sim.getGrid().getElementFast(r, c);
                    if (color != null && !color.equals(Color.BLACK)) {
                        if (!first) sb.append(",");
                        // LARS Bitmap Display treats the 32-bit integer as a color.
                        // When new Color(value) is called, Java extracts Red, Green, and Blue.
                        // However, Color(int) constructor sets alpha to 255 (opaque).
                        // LARS Bitmap Display color format: Red in bits 16-23, Green in bits 8-15, Blue in bits 0-7.
                        int rComp = color.getRed();
                        int gComp = color.getGreen();
                        int bComp = color.getBlue();
                        sb.append("{\"r\":").append(r).append(",\"c\":").append(c)
                                .append(",\"color\":\"#").append(String.format("%02x%02x%02x", rComp, gComp, bComp)).append("\"}");
                        first = false;
                    }
                }
            }
            sb.append("]");
        } else {
            sb.append("\"rows\":0,\"columns\":0,\"pixels\":[]");
        }
        sb.append("}");

        sendJson(ex, 200, sb.toString());
    }

    // --------- Memory Reference Visualization APIs ---------

    private static void handleMemVizConnect(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        final WebExecutionSessionTools tools = requireSessionTools();
        runOnEDT(() -> {
            MemoryReferenceVisualization viz = tools.getOrCreateMemViz();
            if (!viz.isToolConnected()) {
                viz.connectTool();
            }
        });
        sendJson(ex, 200, "{\"status\":\"connected\"}");
    }

    private static void handleMemVizDisconnect(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        final WebExecutionSessionTools tools = requireSessionTools();
        runOnEDT(() -> {
            MemoryReferenceVisualization viz = tools.getOrCreateMemViz();
            if (viz.isToolConnected()) {
                viz.disconnectTool();
            }
        });
        sendJson(ex, 200, "{\"status\":\"disconnected\"}");
    }

    private static void handleMemVizReset(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        final WebExecutionSessionTools tools = requireSessionTools();
        runOnEDT(() -> {
            MemoryReferenceVisualization viz = tools.getOrCreateMemViz();
            viz.forceReset();
        });
        sendJson(ex, 200, "{\"status\":\"reset\"}");
    }

    private static void handleMemVizConfig(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        String wordsPerUnit = getQueryParam(ex, "wordsPerUnit");
        String unitWidth = getQueryParam(ex, "unitWidth");
        String unitHeight = getQueryParam(ex, "unitHeight");
        String displayWidth = getQueryParam(ex, "displayWidth");
        String displayHeight = getQueryParam(ex, "displayHeight");
        String baseAddr = getQueryParam(ex, "baseAddress");
        String drawHashMarks = getQueryParam(ex, "drawHashMarks");

        final WebExecutionSessionTools tools = requireSessionTools();
        runOnEDT(() -> {
            MemoryReferenceVisualization viz = tools.getOrCreateMemViz();
            if (wordsPerUnit != null) viz.getWordsPerUnitSelector().setSelectedItem(wordsPerUnit);
            if (unitWidth != null) viz.getVisualizationUnitPixelWidthSelector().setSelectedItem(unitWidth);
            if (unitHeight != null) viz.getVisualizationUnitPixelHeightSelector().setSelectedItem(unitHeight);
            if (displayWidth != null) viz.getVisualizationPixelWidthSelector().setSelectedItem(displayWidth);
            if (displayHeight != null) viz.getVisualizationPixelHeightSelector().setSelectedItem(displayHeight);
            if (baseAddr != null) {
                String[] choices = viz.getDisplayBaseAddressChoices();
                if (choices != null) {
                    for (String choice : choices) {
                        if (choice != null && choice.startsWith(baseAddr)) {
                            viz.getDisplayBaseAddressSelector().setSelectedItem(choice);
                            break;
                        }
                    }
                }
            }
            if (drawHashMarks != null) {
                viz.getDrawHashMarksSelector().setSelected(Boolean.parseBoolean(drawHashMarks));
            }
        });
        sendJson(ex, 200, "{\"status\":\"configured\"}");
    }

    private static void handleMemVizState(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "GET required");
            return;
        }

        MemoryReferenceVisualization viz = requireSessionTools().getOrCreateMemViz();
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        sb.append("\"connected\":").append(viz.isToolConnected()).append(",");

        int rows = viz.getGridRows();
        int cols = viz.getGridColumns();
        sb.append("\"rows\":").append(rows).append(",");
        sb.append("\"columns\":").append(cols).append(",");
        sb.append("\"grid\":[");
        boolean first = true;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int count = viz.getGridElement(r, c);
                if (!first) sb.append(",");
                sb.append(count);
                first = false;
            }
        }
        sb.append("]");
        sb.append("}");

        sendJson(ex, 200, sb.toString());
    }

    // --------- Cache Simulator ---------

    private static void handleCacheConnect(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        final WebExecutionSessionTools tools = requireSessionTools();
        runOnEDT(() -> {
            CacheSimulator sim = tools.getOrCreateCacheSimulator();
            if (!sim.isToolConnected()) {
                sim.connectTool();
            }
        });
        sendJson(ex, 200, "{\"status\":\"connected\"}");
    }

    private static void handleCacheDisconnect(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        final WebExecutionSessionTools tools = requireSessionTools();
        runOnEDT(() -> {
            CacheSimulator sim = tools.getOrCreateCacheSimulator();
            if (sim.isToolConnected()) {
                sim.disconnectTool();
            }
        });
        sendJson(ex, 200, "{\"status\":\"disconnected\"}");
    }

    private static void handleCacheReset(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        final WebExecutionSessionTools tools = requireSessionTools();
        runOnEDTAndWait(() -> {
            CacheSimulator sim = tools.getOrCreateCacheSimulator();
            invokeCacheSimulatorReset(sim);
        });
        sendJson(ex, 200, "{\"status\":\"reset\"}");
    }

    private static void handleLoongArchXrayOpen(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        final WebExecutionSessionTools tools = requireSessionTools();
        runOnEDTAndWait(() -> {
            LoongArchXray xray = tools.getOrCreateLoongArchXray();
            // Force connection to LARS if not connected
            if (!xray.isToolConnected()) {
                xray.connectTool();
            }
        });
        sendJson(ex, 200, "{\"status\":\"opened\"}");
    }

    // --------- Floating Point Representation ---------

    private static void handleFloatRepOpen(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        final WebExecutionSessionTools tools = requireSessionTools();
        runOnEDTAndWait(() -> {
            lars.tools.FloatRepresentation tool = tools.getOrCreateFloatRepresentation();
            if (!tool.isToolConnected()) {
                tool.connectTool();
            }
        });
        sendJson(ex, 200, "{\"status\":\"opened\"}");
    }

    /**
     * 设置指定浮点寄存器的32位位型值（单精度）。
     * 请求体示例：{"reg":"$f3","hex":"40490FDB"} 或 {"reg":3,"hex":"40490FDB"}。
     */
    private static void handleFloatRepSet(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        String regField = null;
        String hexField = null;
        try {
            // 极简 JSON 解析（仅提取 reg 与 hex 两个字段）
            String s = body.trim();
            // 提取 "reg"
            int ri = s.indexOf("\"reg\"");
            if (ri >= 0) {
                int ci = s.indexOf(':', ri);
                if (ci > ri) {
                    String tail = s.substring(ci + 1).trim();
                    if (tail.startsWith("\"")) {
                        int end = tail.indexOf('"', 1);
                        if (end > 0) regField = tail.substring(1, end);
                    } else {
                        // 可能是数字
                        int end = 0;
                        while (end < tail.length() && (Character.isDigit(tail.charAt(end)))) end++;
                        if (end > 0) regField = tail.substring(0, end);
                    }
                }
            }
            // 提取 "hex"
            int hi = s.indexOf("\"hex\"");
            if (hi >= 0) {
                int ci = s.indexOf(':', hi);
                if (ci > hi) {
                    String tail = s.substring(ci + 1).trim();
                    if (tail.startsWith("\"")) {
                        int end = tail.indexOf('"', 1);
                        if (end > 0) hexField = tail.substring(1, end);
                    }
                }
            }
        } catch (Exception ignore) {}

        if (hexField == null || hexField.isEmpty()) {
            sendError(ex, 400, "Missing hex");
            return;
        }
        // 清洗十六进制字符串
        String cleanHex = hexField.replace("0x", "").replace("0X", "").replaceAll("[^0-9a-fA-F]", "");
        if (cleanHex.length() > 8) cleanHex = cleanHex.substring(cleanHex.length() - 8);
        while (cleanHex.length() < 8) cleanHex = "0" + cleanHex;

        // 解析寄存器号
        int regIndex = -1;
        if (regField != null) {
            regField = regField.trim();
            if (regField.startsWith("$f")) {
                try {
                    regIndex = Integer.parseInt(regField.substring(2));
                } catch (NumberFormatException ignore) {}
            } else {
                try {
                    regIndex = Integer.parseInt(regField);
                } catch (NumberFormatException ignore) {}
            }
        }
        if (regIndex < 0 || regIndex >= 32) {
            sendError(ex, 400, "Invalid reg (expect $f0..$f31 or 0..31)");
            return;
        }

        final int finalRegIndex = regIndex;
        final int value = (int) Long.parseLong(cleanHex, 16);
        runOnEDT(() -> {
            synchronized (Globals.memoryAndRegistersLock) {
                Coprocessor1.setRegisterToInt(finalRegIndex, value);
                // 若 GUI 已打开，刷新 Registers 窗口以便立即可见（与 FloatRepresentation 内的 hack 保持一致）
                if (Globals.getGui() != null) {
                    try {
                        Globals.getGui().getRegistersPane().getCoprocessor1Window().updateRegisters();
                    } catch (Exception ignore) {}
                }
            }
        });
        sendJson(ex, 200, "{\"status\":\"ok\",\"reg\":" + finalRegIndex + ",\"hex\":\"0x" + String.format("%08X", value) + "\"}");
    }

    // --------- Digital Lab Sim ---------

    private static void handleDigitalLabOpen(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        final WebExecutionSessionTools tools = requireSessionTools();
        runOnEDTAndWait(() -> {
            DigitalLabSim dls = tools.getOrCreateDigitalLab();
            if (!dls.isToolConnected()) {
                dls.connectTool();
            }
        });
        sendJson(ex, 200, "{\"status\":\"opened\"}");
    }

    private static void handleDigitalLabKey(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Integer index = extractJsonIntField(body, "index", -1);
        Boolean pressed = "true".equalsIgnoreCase(extractJsonStringField(body, "pressed")) || body.contains("\"pressed\":true");
        if (index == null) index = -1;
        final int idx = index;
        final boolean isPressed = pressed != null ? pressed.booleanValue() : false;
        final WebExecutionSessionTools tools = requireSessionTools();
        runOnEDT(() -> {
            DigitalLabSim dls = tools.getOrCreateDigitalLab();
            dls.setHexKey(idx, isPressed);
        });
        sendJson(ex, 200, "{\"status\":\"ok\"}");
    }

    // --------- Keyboard and Display Simulator APIs ---------

    private static void handleKeyboardOpen(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        requireSessionTools().getOrCreateKeyboardSimulator();
        sendJson(ex, 200, "{\"status\":\"opened\"}");
    }

    private static void handleKeyboardConnect(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        final WebExecutionSessionTools tools = requireSessionTools();
        runOnEDT(() -> {
            KeyboardAndDisplaySimulator sim = tools.getOrCreateKeyboardSimulator();
            if (!sim.isToolConnected()) {
                sim.connectTool();
            }
        });
        sendJson(ex, 200, "{\"status\":\"connected\"}");
    }

    private static void handleKeyboardDisconnect(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        final WebExecutionSessionTools tools = requireSessionTools();
        runOnEDT(() -> {
            KeyboardAndDisplaySimulator sim = tools.getOrCreateKeyboardSimulator();
            if (sim.isToolConnected()) {
                sim.disconnectTool();
            }
        });
        sendJson(ex, 200, "{\"status\":\"disconnected\"}");
    }

    private static void handleKeyboardReset(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }
        final WebExecutionSessionTools tools = requireSessionTools();
        runOnEDT(() -> {
            KeyboardAndDisplaySimulator sim = tools.getOrCreateKeyboardSimulator();
            sim.forceReset();
        });
        sendJson(ex, 200, "{\"status\":\"reset\"}");
    }

    private static void handleKeyboardState(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "GET required");
            return;
        }
        KeyboardAndDisplaySimulator sim = requireSessionTools().getOrCreateKeyboardSimulator();
        boolean connected = sim.isToolConnected();
        String displayText = sim.getDisplayText();
        StringBuilder sb = new StringBuilder();
        sb.append("{\"connected\":").append(connected);
        sb.append(",\"receiverControl\":").append(KeyboardAndDisplaySimulator.RECEIVER_CONTROL);
        sb.append(",\"receiverData\":").append(KeyboardAndDisplaySimulator.RECEIVER_DATA);
        sb.append(",\"transmitterControl\":").append(KeyboardAndDisplaySimulator.TRANSMITTER_CONTROL);
        sb.append(",\"transmitterData\":").append(KeyboardAndDisplaySimulator.TRANSMITTER_DATA);
        sb.append(",\"display\":\"").append(escapeJson(displayText)).append("\"");
        sb.append("}");
        sendJson(ex, 200, sb.toString());
    }

    private static void handleCacheConfig(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "POST required");
            return;
        }

        String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        String placementPolicy = extractJsonStringField(body, "placementPolicy");
        String replacementPolicy = extractJsonStringField(body, "replacementPolicy");
        Integer setSize = extractJsonIntField(body, "setSize", null);
        Integer numBlocks = extractJsonIntField(body, "numBlocks", null);
        Integer blockSize = extractJsonIntField(body, "blockSize", null);

        if (placementPolicy == null || replacementPolicy == null || setSize == null || numBlocks == null || blockSize == null) {
            sendError(ex, 400, "Missing config fields");
            return;
        }

        final WebExecutionSessionTools tools = requireSessionTools();
        runOnEDTAndWait(() -> {
            CacheSimulator sim = tools.getOrCreateCacheSimulator();
            // Set combo selections in an order that allows the set-size model to update correctly.
            setComboBoxSelectedItem(sim, "cachePlacementSelector", placementPolicy);
            setComboBoxSelectedItem(sim, "cacheReplacementSelector", replacementPolicy);
            setComboBoxSelectedItem(sim, "cacheBlockCountSelector", String.valueOf(numBlocks));
            setComboBoxSelectedItem(sim, "cacheBlockSizeSelector", String.valueOf(blockSize));
            setComboBoxSelectedItem(sim, "cacheSetSizeSelector", String.valueOf(setSize));

            // Ensure cache blocks, counters, and animation highlights are consistent.
            invokeCacheSimulatorReset(sim);
        });

        sendJson(ex, 200, "{\"status\":\"configured\"}");
    }

    private static void handleCacheState(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            sendError(ex, 405, "GET required");
            return;
        }

        CacheSimulator sim = requireSessionTools().getOrCreateCacheSimulator();
        boolean connected = sim.isToolConnected();

        int memoryAccessCount = getIntField(sim, "memoryAccessCount", 0);
        int cacheHitCount = getIntField(sim, "cacheHitCount", 0);
        int cacheMissCount = getIntField(sim, "cacheMissCount", 0);
        double cacheHitRate = getDoubleField(sim, "cacheHitRate", 0.0);
        double cacheHitRatePercent = cacheHitRate * 100.0;

        int cacheSizeBytes = 0;
        try {
            Object csdObj = getFieldRecursive(sim, "cacheSizeDisplay");
            if (csdObj instanceof JTextField) {
                String txt = ((JTextField) csdObj).getText();
                cacheSizeBytes = Integer.parseInt(txt.trim());
            }
        } catch (Exception ignored) {
            // ignore
        }

        // Extract cache blocks (valid/tag) + animation highlight state (hit/miss) so the frontend matches GUI.
        Object theCache = getFieldRecursive(sim, "theCache");
        Object blocksArrayObj = (theCache != null) ? getFieldRecursive(theCache, "blocks") : null;

        Object animationsObj = getFieldRecursive(sim, "animations");
        Object animBlocksArrayObj = (animationsObj != null) ? getFieldRecursive(animationsObj, "blocks") : null;

        Color hitColor = null;
        Color missColor = null;
        if (animationsObj != null) {
            try {
                hitColor = (Color) getFieldRecursive(animationsObj, "hitColor");
                missColor = (Color) getFieldRecursive(animationsObj, "missColor");
            } catch (Exception ignored) {
                // ignore
            }
        }

        int numBlocks = 0;
        if (blocksArrayObj != null && blocksArrayObj.getClass().isArray()) {
            numBlocks = Array.getLength(blocksArrayObj);
        }

        StringBuilder sb = new StringBuilder();
        sb.append("{");
        sb.append("\"connected\":").append(connected).append(",");
        sb.append("\"memoryAccessCount\":").append(memoryAccessCount).append(",");
        sb.append("\"cacheHitCount\":").append(cacheHitCount).append(",");
        sb.append("\"cacheMissCount\":").append(cacheMissCount).append(",");
        sb.append("\"cacheHitRate\":").append(cacheHitRate).append(",");
        sb.append("\"cacheHitRatePercent\":").append(String.format(java.util.Locale.US, "%.3f", cacheHitRatePercent)).append(",");
        sb.append("\"cacheSizeBytes\":").append(cacheSizeBytes).append(",");
        sb.append("\"numBlocks\":").append(numBlocks).append(",");
        sb.append("\"blocks\":[");

        for (int i = 0; i < numBlocks; i++) {
            if (i > 0) sb.append(",");

            Object blockObj = (blocksArrayObj != null) ? Array.get(blocksArrayObj, i) : null;
            boolean valid = getBooleanField(blockObj, "valid", false);
            int tag = getIntField(blockObj, "tag", -1);

            String lastOp = null;
            if (animBlocksArrayObj != null && animBlocksArrayObj.getClass().isArray()) {
                try {
                    if (i < Array.getLength(animBlocksArrayObj)) {
                        Object tfObj = Array.get(animBlocksArrayObj, i);
                        if (tfObj instanceof JTextField && hitColor != null && missColor != null) {
                            Color bg = ((JTextField) tfObj).getBackground();
                            if (hitColor.equals(bg)) {
                                lastOp = "hit";
                            } else if (missColor.equals(bg)) {
                                lastOp = "miss";
                            }
                        }
                    }
                } catch (Exception ignored) {
                    // ignore
                }
            }

            sb.append("{");
            sb.append("\"index\":").append(i).append(",");
            sb.append("\"valid\":").append(valid).append(",");
            sb.append("\"tag\":").append(tag).append(",");
            sb.append("\"lastOp\":").append(lastOp == null ? "null" : "\"" + lastOp + "\"");
            sb.append("}");
        }

        sb.append("]");
        sb.append("}");

        sendJson(ex, 200, sb.toString());
    }

    // ---------------- Cache reflection & JSON helpers ----------------
    private static Object getFieldRecursive(Object obj, String fieldName) {
        if (obj == null || fieldName == null) return null;
        Class<?> c = obj.getClass();
        while (c != null) {
            try {
                Field f = c.getDeclaredField(fieldName);
                f.setAccessible(true);
                return f.get(obj);
            } catch (NoSuchFieldException e) {
                c = c.getSuperclass();
            } catch (Exception e) {
                return null;
            }
        }
        return null;
    }

    private static int getIntField(Object obj, String fieldName, int defaultValue) {
        if (obj == null || fieldName == null) return defaultValue;
        try {
            Object v = getFieldRecursive(obj, fieldName);
            if (v instanceof Number) return ((Number) v).intValue();
            return defaultValue;
        } catch (Exception ignored) {
            return defaultValue;
        }
    }

    private static double getDoubleField(Object obj, String fieldName, double defaultValue) {
        if (obj == null || fieldName == null) return defaultValue;
        try {
            Object v = getFieldRecursive(obj, fieldName);
            if (v instanceof Number) return ((Number) v).doubleValue();
            return defaultValue;
        } catch (Exception ignored) {
            return defaultValue;
        }
    }

    private static boolean getBooleanField(Object obj, String fieldName, boolean defaultValue) {
        if (obj == null || fieldName == null) return defaultValue;
        try {
            Object v = getFieldRecursive(obj, fieldName);
            if (v instanceof Boolean) return (Boolean) v;
            return defaultValue;
        } catch (Exception ignored) {
            return defaultValue;
        }
    }

    private static void setComboBoxSelectedItem(Object sim, String comboFieldName, String desiredValue) {
        Object cbObj = getFieldRecursive(sim, comboFieldName);
        if (!(cbObj instanceof JComboBox)) return;
        JComboBox cb = (JComboBox) cbObj;
        try {
            // Prefer model scan to avoid "selectedItem becomes null" edge-cases.
            javax.swing.ComboBoxModel model = cb.getModel();
            for (int i = 0; i < model.getSize(); i++) {
                Object el = model.getElementAt(i);
                if (el != null && desiredValue.equals(String.valueOf(el))) {
                    cb.setSelectedIndex(i);
                    return;
                }
            }
        } catch (Exception ignored) {
            // ignore
        }
        try {
            cb.setSelectedItem(desiredValue);
        } catch (Exception ignored) {
            // ignore
        }
    }

    private static void invokeCacheSimulatorReset(CacheSimulator sim) {
        try {
            Method m = CacheSimulator.class.getDeclaredMethod("reset");
            m.setAccessible(true);
            m.invoke(sim);
        } catch (Exception ignored) {
            // ignore
        }
    }

    private static String extractJsonStringField(String json, String key) {
        if (json == null || key == null) return null;
        try {
            Pattern p = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*\"([^\"]*)\"", Pattern.DOTALL);
            Matcher m = p.matcher(json);
            if (m.find()) return m.group(1);
        } catch (Exception ignored) {
            // ignore
        }
        return null;
    }

    private static Integer extractJsonIntField(String json, String key, Integer defaultValue) {
        if (json == null || key == null) return defaultValue;
        try {
            // Accept both number and quoted-number.
            Pattern p = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*\"?(-?\\d+)\"?");
            Matcher m = p.matcher(json);
            if (m.find()) return Integer.parseInt(m.group(1));
        } catch (Exception ignored) {
            // ignore
        }
        return defaultValue;
    }

}
