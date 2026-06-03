package lars.loongarch.hardware;

import java.util.Observer;

import lars.Globals;
import lars.GuiHighlightMirror;
import lars.assembler.SymbolTable;
import lars.loongarch.instructions.Instruction;
import lars.util.Binary;

public class RegisterFile64 {
    public static final int STACK_POINTER_REGISTER = 3;
    public static final int REGISTER_NUM = 32;

    private static Register64[] regFile = {
            new Register64("$r0", 0, 0L),    // $zero 恒为0
            new Register64("$r1", 1, 0L),    // $ra 返回地址
            new Register64("$r2", 2, 0L),    // $tp 线程指针
            new Register64("$r3", STACK_POINTER_REGISTER, Memory.stackPointer), // $sp
            new Register64("$r4", 4, 0L),    // $a0
            new Register64("$r5", 5, 0L),    // $a1
            new Register64("$r6", 6, 0L),    // $a2
            new Register64("$r7", 7, 0L),    // $a3
            new Register64("$r8", 8, 0L),    // $a4
            new Register64("$r9", 9, 0L),    // $a5
            new Register64("$r10", 10, 0L),  // $a6
            new Register64("$r11", 11, 0L),  // $a7
            new Register64("$r12", 12, 0L),  // $t0
            new Register64("$r13", 13, 0L),  // $t1
            new Register64("$r14", 14, 0L),  // $t2
            new Register64("$r15", 15, 0L),  // $t3
            new Register64("$r16", 16, 0L),  // $t4
            new Register64("$r17", 17, 0L),  // $t5
            new Register64("$r18", 18, 0L),  // $t6
            new Register64("$r19", 19, 0L),  // $t7
            new Register64("$r20", 20, 0L),  // $t8
            new Register64("$r21", 21, 0L),  // 保留
            new Register64("$r22", 22, 0L),  // $fp
            new Register64("$r23", 23, 0L),  // $s0
            new Register64("$r24", 24, 0L),  // $s1
            new Register64("$r25", 25, 0L),  // $s2
            new Register64("$r26", 26, 0L),  // $s3
            new Register64("$r27", 27, 0L),  // $s4
            new Register64("$r28", 28, 0L),  // $s5
            new Register64("$r29", 29, 0L),  // $s6
            new Register64("$r30", 30, 0L),  // $s7
            new Register64("$r31", 31, 0L)   // $s8
    };

    private static Register64 programCounter = new Register64("pc", 32, Memory.textBaseAddress);
    private static Register64 stableCounterHigh = new Register64("StableCounter", 35, 0L);
    private static Register64 stableCounterLow = new Register64("StableCounter", 36, 0L);

    /**
     * 更新寄存器值
     * $r0恒为0，任何写入都被忽略
     */
    public static long updateRegister(int num, long val) {
        long old = 0L;

        // 龙芯特性：$r0恒为0
        if (num == 0) {
            return 0L;
        }

        if (num > 0 && num < REGISTER_NUM) {
            old = regFile[num].setValue(val);
            // 只有在Globals和BackStepper都可用时才记录
            if (Globals.getSettings() != null && 
                Globals.getSettings().getBackSteppingEnabled() &&
                Globals.program != null) {
                Globals.program.getBackStepper().addRegisterFileRestore(num, (int)old);
            }
        } else if (num == 35) {
            // 更新 stableCounterHigh 寄存器
            old = (Globals.getSettings() != null && 
                   Globals.getSettings().getBackSteppingEnabled() &&
                   Globals.program != null)
                    ? Globals.program.getBackStepper().addRegisterFileRestore(num, (int)stableCounterHigh.setValue(val))
                    : stableCounterHigh.setValue(val);
        } else if (num == 36) {
            // 更新 stableCounterLow 寄存器
            old = (Globals.getSettings() != null && 
                   Globals.getSettings().getBackSteppingEnabled() &&
                   Globals.program != null)
                    ? Globals.program.getBackStepper().addRegisterFileRestore(num, (int)stableCounterLow.setValue(val))
                    : stableCounterLow.setValue(val);
        }

        return old;
    }

    /**
     * 根据名称更新寄存器
     * */
    public static void updateRegister(String reg, long val) {
        if (reg.equals("$r0") || reg.equals("$zero")) {
            return;
        }

        for (int i = 0; i < REGISTER_NUM; i++) {
            if (regFile[i].getName().equals(reg)) {
                updateRegister(i, val);
                break;
            }
        }
    }

    /**
     * 获取寄存器值
     */
    public static long getValue(int num) {
        if (num == 33) {
            return regFile[4].getValue();
        } else if (num == 34) {
            return regFile[5].getValue();
        } else
            return regFile[num].getValue();

    }

    /**
     * 更新寄存器值（不触发观察者通知，用于测试）
     * $r0恒为0，任何写入都被忽略
     */
    public static long updateRegisterNoNotify(int num, long val) {
        long old = 0L;

        // 龙芯特性：$r0恒为0
        if (num == 0) {
            return 0L;
        }

        if (num > 0 && num < REGISTER_NUM) {
            old = regFile[num].setValueNoNotify(val);
        }

        return old;
    }

    /**
     * 获取寄存器值（不触发观察者通知，用于测试）
     */
    public static long getValueNoNotify(int num) {
        if (num == 0) {
            return 0L;
        }
        if (num > 0 && num < REGISTER_NUM) {
            return regFile[num].getValueNoNotify();
        }
        return 0L;
    }

    /**
     * 根据名称获取寄存器编号
     */
    public static int getNumber(String name) {
        // 先匹配纯寄存器别名/编号，避免把类似 0x3F 这样的十六进制常量
        // 误判成 "$x" 风格之外的寄存器别名。
        switch (name) {
            case "$zero": return 0;
            case "$ra": return 1;
            case "$tp": return 2;
            case "$sp": return 3;
            case "$fp": return 22;
        }

        // $a0 ~ $a7
        if (name.matches("\\$a[0-7]")) {
            return 4 + Integer.parseInt(name.substring(2));
        }

        // $t0 ~ $t8
        if (name.matches("\\$t[0-8]")) {
            return 12 + Integer.parseInt(name.substring(2));
        }

        // $s0 ~ $s8
        if (name.matches("\\$s[0-8]")) {
            return 23 + Integer.parseInt(name.substring(2));
        }

        // $r0 ~ $r31
        if (name.matches("\\$r([0-9]|[12][0-9]|3[01])")) {
            return Integer.parseInt(name.substring(2));
        }

        if (name.matches("\\$(?:[0-9]|[12][0-9]|3[01])")) {
            return Integer.parseInt(name.substring(1));
        }

        return -1;
    }

    /**
     * 获取寄存器对象
     */
    public static Register64 getUserRegister(String name) {
        int num = getNumber(name);
        if (num >= 0 && num < REGISTER_NUM) {
            return regFile[num];
        }
        return null;
    }

    /**
     * 获取所有寄存器
     */
    public static Register64[] getRegisters() { return regFile; }

    /**
     * 重置所有寄存器
     */
    public static void resetRegisters() {
        for (int i = 0; i < REGISTER_NUM; i++) {
            regFile[i].resetValue();
        }
        // 只有在Globals可用时才初始化PC
        if (Globals.getSettings() != null) {
            initializeProgramCounter(Globals.getSettings().getStartAtMain());
        } else {
            initializeProgramCounter(programCounter.getResetValue());
        }
        stableCounterHigh.resetValue();
        stableCounterLow.resetValue();
    }

    /**
     * 初始化PC
     */
    public static void initializeProgramCounter(long value) {
        programCounter.setValue(value);
        Memory.lastExecutedInstructionAddress = -1;
    }

    /**
     * 初始化PC（支持main标签）
     */
    public static void initializeProgramCounter(boolean startAtMain) {
        // 只有在Globals可用时才查找main标签
        if (Globals.symbolTable != null) {
            long mainAddr = Globals.symbolTable.getAddress(SymbolTable.getStartLabel());
            if (startAtMain && mainAddr != SymbolTable.NOT_FOUND
                && (Memory.inTextSegment(mainAddr) || Memory.inKernelTextSegment(mainAddr))) {
                initializeProgramCounter(mainAddr);
                return;
            }
        }
        initializeProgramCounter((int)programCounter.getResetValue());
    }

    /**
     * 获取64位PC（用于64位模式）
     */
    public static long getProgramCounterLong() {
        return programCounter.getValue();
    }
    
    /**
     * 设置64位PC（用于64位模式）
     * @return 旧的PC值
     */
    public static long setProgramCounterLong(long value) {
        long old = programCounter.getValue();
        programCounter.setValue(value);
        if (Globals.getSettings() != null && 
            Globals.getSettings().getBackSteppingEnabled() &&
            Globals.program != null) {
            Globals.program.getBackStepper().addPCRestore64(old);
        }
        return old;
    }
    
    /**
     * 设置PC（兼容32位和64位模式）
     */
    public static long setProgramCounter(long value) {
        long old = programCounter.getValue();
        programCounter.setValue(value);
        // 只有在Globals和BackStepper都可用时才记录
        if (Globals.getSettings() != null && 
            Globals.getSettings().getBackSteppingEnabled() &&
            Globals.program != null) {
            Globals.program.getBackStepper().addPCRestore(old);
        }
        return old;
    }

    /**
     * 获取PC（兼容32位和64位模式）
     * 32位模式返回低32位，64位模式也返回int以保持兼容性
     */
    public static int getProgramCounter() { 
        return (int)programCounter.getValue(); 
    }

    /**
     * 返回程序计数器寄存器对象。谨慎使用。
     * 
     * @return 程序计数器的 Register64 对象
     */
    public static Register64 getProgramCounterRegister() {
        return programCounter;
    }

    /**
     * PC自增
     */
    public static void incrementPC() {
        programCounter.setValue(programCounter.getValue() + Instruction.INSTRUCTION_LENGTH);
    }

    /**
     * 添加观察者到所有寄存器
     */
    public static void addRegistersObserver(Observer observer) {
        for (int i = 0; i < REGISTER_NUM; i++) {
            regFile[i].addObserver(observer);
        }
    }

    /**
     * 删除观察者
     */
    public static void deleteRegistersObserver(Observer observer) {
        for (int i = 0; i < REGISTER_NUM; i++) {
            regFile[i].deleteObserver(observer);
        }
    }

    /**
     * 获取稳定计数器高位寄存器
     */
    public static Register64 getStableCounterHighRegister() {
        return stableCounterHigh;
    }

    /**
     * 获取稳定计数器低位寄存器
     */
    public static Register64 getStableCounterLowRegister() {
        return stableCounterLow;
    }

    /**
     * 仅当 {@code r} 为通用寄存器 {@code regFile[0..REGISTER_NUM-1]} 时更新 {@link GuiHighlightMirror} 并返回 true。
     * PC、稳定计数器与 Swing {@link RegisterFile64#addRegistersObserver} 的范围一致——不对其注册观察者，
     * 故写入它们时不更新镜像，保留上一次 GPR 高亮，与桌面整数寄存器窗行为一致。
     */
    public static boolean tryRecordIntHighlight(Register64 r) {
        if (r == programCounter || r == stableCounterHigh || r == stableCounterLow) {
            return false;
        }
        for (int i = 0; i < REGISTER_NUM; i++) {
            if (regFile[i] == r) {
                GuiHighlightMirror.lastRegisterTab = "int";
                GuiHighlightMirror.lastRegisterKey = regFile[i].getName() + "#" + i;
                return true;
            }
        }
        return false;
    }

    /**
     * Web 多会话：导出 GPR、PC、稳定计数器到缓冲区（长度至少 35）。
     * buf[0..31] 为 $r0..$r31，buf[32] 为 PC，buf[33]/buf[34] 为稳定计数器高/低。
     */
    public static void webExportScalarCpu(long[] buf) {
        for (int i = 0; i < REGISTER_NUM; i++) {
            buf[i] = getValueNoNotify(i);
        }
        buf[32] = programCounter.getValueNoNotify();
        buf[33] = stableCounterHigh.getValueNoNotify();
        buf[34] = stableCounterLow.getValueNoNotify();
    }

    /**
     * Web 多会话：从缓冲区恢复 GPR/PC/稳定计数器（与 {@link #webExportScalarCpu} 配对）。
     */
    public static void webImportScalarCpu(long[] buf) {
        regFile[0].setValueNoNotify(0L);
        for (int i = 1; i < REGISTER_NUM; i++) {
            updateRegisterNoNotify(i, buf[i]);
        }
        programCounter.setValueNoNotify(buf[32]);
        stableCounterHigh.setValueNoNotify(buf[33]);
        stableCounterLow.setValueNoNotify(buf[34]);
    }
}
