package lars.loongarch.hardware;

import lars.loongarch.instructions.Instruction;

/**
 * LoongArch 64位指令解码器
 * 根据指令生成控制信号
 * 
 * 实现指南 4.2节：指令解码生成控制信号
 */
public class InstructionDecoder {
    
    /**
     * 根据32位机器指令生成控制信号
     * 
     * @param instruction 32位机器指令
     * @return 控制信号对象
     */
    public static ControlSignals decode(int instruction) {
        ControlSignals signals = new ControlSignals();
        
        // 提取操作码字段
        // LoongArch指令格式：不同指令类型的操作码位置不同
        // 我们需要根据高位来判断指令类型
        
        int opcode = (instruction >>> 26) & 0x3F;  // 高6位
        int opcode10 = (instruction >>> 22) & 0x3FF; // 高10位
        int opcode17 = (instruction >>> 15) & 0x1FFFF; // 高17位
        int opcode22 = (instruction >>> 10) & 0x3FFFFF; // 高22位
        
        // 提取寄存器字段
        int rd = instruction & 0x1F;           // [4:0]
        int rj = (instruction >>> 5) & 0x1F;   // [9:5]
        int rk = (instruction >>> 10) & 0x1F;  // [14:10]
        
        // 提取立即数字段
        int imm12 = (instruction >>> 10) & 0xFFF;  // [21:10]
        int imm16 = (instruction >>> 10) & 0xFFFF; // [25:10]
        
        // 根据操作码解码指令
        decodeByOpcode(signals, opcode, opcode10, opcode17, opcode22, instruction);
        
        return signals;
    }
    
    /**
     * 根据操作码解码指令并设置控制信号
     */
    private static void decodeByOpcode(ControlSignals signals, int opcode, 
                                       int opcode10, int opcode17, int opcode22,
                                       int instruction) {
        
        // 3R型指令 (opcode 17位)
        if (opcode17 == 0x00020) { // ADD.W
            signals.setAluOp(ControlSignals.AluOp.ADD);
            signals.setRegWrite(true);
            signals.setWbSel(ControlSignals.WbSel.ALU_RESULT);
            signals.setAluSrc(false);
            return;
        }
        
        if (opcode17 == 0x00022) { // SUB.W
            signals.setAluOp(ControlSignals.AluOp.SUB);
            signals.setRegWrite(true);
            signals.setWbSel(ControlSignals.WbSel.ALU_RESULT);
            signals.setAluSrc(false);
            return;
        }
        
        if (opcode17 == 0x00029) { // AND
            signals.setAluOp(ControlSignals.AluOp.AND);
            signals.setRegWrite(true);
            signals.setWbSel(ControlSignals.WbSel.ALU_RESULT);
            signals.setAluSrc(false);
            return;
        }
        
        if (opcode17 == 0x0002A) { // OR
            signals.setAluOp(ControlSignals.AluOp.OR);
            signals.setRegWrite(true);
            signals.setWbSel(ControlSignals.WbSel.ALU_RESULT);
            signals.setAluSrc(false);
            return;
        }
        
        if (opcode17 == 0x0002B) { // XOR
            signals.setAluOp(ControlSignals.AluOp.XOR);
            signals.setRegWrite(true);
            signals.setWbSel(ControlSignals.WbSel.ALU_RESULT);
            signals.setAluSrc(false);
            return;
        }
        
        if (opcode17 == 0x0002E) { // SLL.W - 逻辑左移
            signals.setAluOp(ControlSignals.AluOp.SLL);
            signals.setRegWrite(true);
            signals.setWbSel(ControlSignals.WbSel.ALU_RESULT);
            signals.setAluSrc(false);
            return;
        }
        
        if (opcode17 == 0x0002F) { // SRL.W - 逻辑右移
            signals.setAluOp(ControlSignals.AluOp.SRL);
            signals.setRegWrite(true);
            signals.setWbSel(ControlSignals.WbSel.ALU_RESULT);
            signals.setAluSrc(false);
            return;
        }
        
        if (opcode17 == 0x00030) { // SRA.W - 算术右移
            signals.setAluOp(ControlSignals.AluOp.SRA);
            signals.setRegWrite(true);
            signals.setWbSel(ControlSignals.WbSel.ALU_RESULT);
            signals.setAluSrc(false);
            return;
        }
        
        if (opcode17 == 0x0001C) { // MUL.W
            signals.setAluOp(ControlSignals.AluOp.MUL);
            signals.setRegWrite(true);
            signals.setWbSel(ControlSignals.WbSel.ALU_RESULT);
            signals.setAluSrc(false);
            return;
        }
        
        if (opcode17 == 0x00021) { // DIV.W
            signals.setAluOp(ControlSignals.AluOp.DIV);
            signals.setRegWrite(true);
            signals.setWbSel(ControlSignals.WbSel.ALU_RESULT);
            signals.setAluSrc(false);
            return;
        }
        
        if (opcode17 == 0x00023) { // MOD.W
            signals.setAluOp(ControlSignals.AluOp.MOD);
            signals.setRegWrite(true);
            signals.setWbSel(ControlSignals.WbSel.ALU_RESULT);
            signals.setAluSrc(false);
            return;
        }
        
        // 64位算术指令
        if (opcode17 == 0x00021) { // ADD.D
            signals.setAluOp(ControlSignals.AluOp.ADD);
            signals.setRegWrite(true);
            signals.setWbSel(ControlSignals.WbSel.ALU_RESULT);
            signals.setAluSrc(false);
            return;
        }
        
        if (opcode17 == 0x00023) { // SUB.D
            signals.setAluOp(ControlSignals.AluOp.SUB);
            signals.setRegWrite(true);
            signals.setWbSel(ControlSignals.WbSel.ALU_RESULT);
            signals.setAluSrc(false);
            return;
        }
        
        // 2RI12型指令 (立即数指令)
        if (opcode10 == 0x00A) { // ADDI.W
            signals.setAluOp(ControlSignals.AluOp.ADD);
            signals.setAluSrc(true); // 使用立即数
            signals.setRegWrite(true);
            signals.setWbSel(ControlSignals.WbSel.ALU_RESULT);
            return;
        }
        
        if (opcode10 == 0x00B) { // ADDI.D
            signals.setAluOp(ControlSignals.AluOp.ADD);
            signals.setAluSrc(true);
            signals.setRegWrite(true);
            signals.setWbSel(ControlSignals.WbSel.ALU_RESULT);
            return;
        }
        
        if (opcode10 == 0x00D) { // ANDI
            signals.setAluOp(ControlSignals.AluOp.AND);
            signals.setAluSrc(true);
            signals.setRegWrite(true);
            signals.setWbSel(ControlSignals.WbSel.ALU_RESULT);
            return;
        }
        
        if (opcode10 == 0x00E) { // ORI
            signals.setAluOp(ControlSignals.AluOp.OR);
            signals.setAluSrc(true);
            signals.setRegWrite(true);
            signals.setWbSel(ControlSignals.WbSel.ALU_RESULT);
            return;
        }
        
        if (opcode10 == 0x00F) { // XORI
            signals.setAluOp(ControlSignals.AluOp.XOR);
            signals.setAluSrc(true);
            signals.setRegWrite(true);
            signals.setWbSel(ControlSignals.WbSel.ALU_RESULT);
            return;
        }
        
        // 移位立即数指令
        if (opcode17 == 0x00410) { // SLLI.W
            signals.setAluOp(ControlSignals.AluOp.SLL);
            signals.setAluSrc(true);
            signals.setRegWrite(true);
            signals.setWbSel(ControlSignals.WbSel.ALU_RESULT);
            return;
        }
        
        if (opcode17 == 0x00411) { // SLLI.D
            signals.setAluOp(ControlSignals.AluOp.SLL);
            signals.setAluSrc(true);
            signals.setRegWrite(true);
            signals.setWbSel(ControlSignals.WbSel.ALU_RESULT);
            return;
        }
        
        if (opcode17 == 0x00448) { // SRLI.W
            signals.setAluOp(ControlSignals.AluOp.SRL);
            signals.setAluSrc(true);
            signals.setRegWrite(true);
            signals.setWbSel(ControlSignals.WbSel.ALU_RESULT);
            return;
        }
        
        if (opcode17 == 0x00449) { // SRLI.D
            signals.setAluOp(ControlSignals.AluOp.SRL);
            signals.setAluSrc(true);
            signals.setRegWrite(true);
            signals.setWbSel(ControlSignals.WbSel.ALU_RESULT);
            return;
        }
        
        if (opcode17 == 0x00488) { // SRAI.W
            signals.setAluOp(ControlSignals.AluOp.SRA);
            signals.setAluSrc(true);
            signals.setRegWrite(true);
            signals.setWbSel(ControlSignals.WbSel.ALU_RESULT);
            return;
        }
        
        if (opcode17 == 0x00489) { // SRAI.D
            signals.setAluOp(ControlSignals.AluOp.SRA);
            signals.setAluSrc(true);
            signals.setRegWrite(true);
            signals.setWbSel(ControlSignals.WbSel.ALU_RESULT);
            return;
        }
        
        // 位操作指令
        if (opcode10 == 0x002) { // BSTRINS.W
            signals.setAluOp(ControlSignals.AluOp.BSTRINS);
            signals.setRegWrite(true);
            signals.setWbSel(ControlSignals.WbSel.ALU_RESULT);
            signals.setAluSrc(false);
            return;
        }
        
        if (opcode10 == 0x003) { // BSTRINS.D
            signals.setAluOp(ControlSignals.AluOp.BSTRINS);
            signals.setRegWrite(true);
            signals.setWbSel(ControlSignals.WbSel.ALU_RESULT);
            signals.setAluSrc(false);
            return;
        }
        
        if (opcode10 == 0x006) { // BSTRPICK.W
            signals.setAluOp(ControlSignals.AluOp.BSTRPICK);
            signals.setRegWrite(true);
            signals.setWbSel(ControlSignals.WbSel.ALU_RESULT);
            signals.setAluSrc(false);
            return;
        }
        
        if (opcode10 == 0x007) { // BSTRPICK.D
            signals.setAluOp(ControlSignals.AluOp.BSTRPICK);
            signals.setRegWrite(true);
            signals.setWbSel(ControlSignals.WbSel.ALU_RESULT);
            signals.setAluSrc(false);
            return;
        }
        
        // 访存指令
        if (opcode10 == 0x0A0) { // LD.B - 加载字节
            signals.setAluOp(ControlSignals.AluOp.ADD);
            signals.setAluSrc(true);
            signals.setMemRead(true);
            signals.setRegWrite(true);
            signals.setWbSel(ControlSignals.WbSel.MEM_DATA);
            return;
        }
        
        if (opcode10 == 0x0A1) { // LD.H - 加载半字
            signals.setAluOp(ControlSignals.AluOp.ADD);
            signals.setAluSrc(true);
            signals.setMemRead(true);
            signals.setRegWrite(true);
            signals.setWbSel(ControlSignals.WbSel.MEM_DATA);
            return;
        }
        
        if (opcode10 == 0x0A2) { // LD.W - 加载字
            signals.setAluOp(ControlSignals.AluOp.ADD);
            signals.setAluSrc(true);
            signals.setMemRead(true);
            signals.setRegWrite(true);
            signals.setWbSel(ControlSignals.WbSel.MEM_DATA);
            return;
        }
        
        if (opcode10 == 0x0A3) { // LD.D - 加载双字
            signals.setAluOp(ControlSignals.AluOp.ADD);
            signals.setAluSrc(true);
            signals.setMemRead(true);
            signals.setRegWrite(true);
            signals.setWbSel(ControlSignals.WbSel.MEM_DATA);
            return;
        }
        
        if (opcode10 == 0x0A4) { // ST.B - 存储字节
            signals.setAluOp(ControlSignals.AluOp.ADD);
            signals.setAluSrc(true);
            signals.setMemWrite(true);
            signals.setRegWrite(false);
            return;
        }
        
        if (opcode10 == 0x0A5) { // ST.H - 存储半字
            signals.setAluOp(ControlSignals.AluOp.ADD);
            signals.setAluSrc(true);
            signals.setMemWrite(true);
            signals.setRegWrite(false);
            return;
        }
        
        if (opcode10 == 0x0A6) { // ST.W - 存储字
            signals.setAluOp(ControlSignals.AluOp.ADD);
            signals.setAluSrc(true);
            signals.setMemWrite(true);
            signals.setRegWrite(false);
            return;
        }
        
        if (opcode10 == 0x0A7) { // ST.D - 存储双字
            signals.setAluOp(ControlSignals.AluOp.ADD);
            signals.setAluSrc(true);
            signals.setMemWrite(true);
            signals.setRegWrite(false);
            return;
        }
        
        // 分支指令
        if (opcode == 0x16) { // BEQ - 相等分支
            signals.setAluOp(ControlSignals.AluOp.SUB);
            signals.setBranch(true);
            signals.setRegWrite(false);
            return;
        }
        
        if (opcode == 0x17) { // BNE - 不等分支
            signals.setAluOp(ControlSignals.AluOp.SUB);
            signals.setBranch(true);
            signals.setRegWrite(false);
            return;
        }
        
        if (opcode == 0x18) { // BLT - 小于分支
            signals.setAluOp(ControlSignals.AluOp.SUB);
            signals.setBranch(true);
            signals.setRegWrite(false);
            return;
        }
        
        if (opcode == 0x19) { // BGE - 大于等于分支
            signals.setAluOp(ControlSignals.AluOp.SUB);
            signals.setBranch(true);
            signals.setRegWrite(false);
            return;
        }
        
        if (opcode == 0x1A) { // BLTU - 无符号小于分支
            signals.setAluOp(ControlSignals.AluOp.SUB);
            signals.setBranch(true);
            signals.setRegWrite(false);
            return;
        }
        
        if (opcode == 0x1B) { // BGEU - 无符号大于等于分支
            signals.setAluOp(ControlSignals.AluOp.SUB);
            signals.setBranch(true);
            signals.setRegWrite(false);
            return;
        }
        
        // 跳转指令
        if (opcode == 0x14) { // B - 无条件跳转
            signals.setJump(true);
            signals.setRegWrite(false);
            return;
        }
        
        if (opcode == 0x15) { // BL - 跳转并链接
            signals.setJump(true);
            signals.setRegWrite(true);
            signals.setWbSel(ControlSignals.WbSel.PC_PLUS_4);
            return;
        }
        
        if (opcode22 == 0x004C00) { // JIRL - 间接跳转并链接
            signals.setJump(true);
            signals.setRegWrite(true);
            signals.setWbSel(ControlSignals.WbSel.PC_PLUS_4);
            return;
        }
        
        // 默认：NOP或未识别指令
        signals.setRegWrite(false);
    }
    
    /**
     * 获取指令的助记符（用于调试）
     */
    public static String getInstructionMnemonic(int instruction) {
        int opcode = (instruction >>> 26) & 0x3F;
        int opcode10 = (instruction >>> 22) & 0x3FF;
        int opcode17 = (instruction >>> 15) & 0x1FFFF;
        
        // 3R型指令
        if (opcode17 == 0x00020) return "ADD.W";
        if (opcode17 == 0x00022) return "SUB.W";
        if (opcode17 == 0x00021) return "ADD.D";
        if (opcode17 == 0x00023) return "SUB.D";
        if (opcode17 == 0x00029) return "AND";
        if (opcode17 == 0x0002A) return "OR";
        if (opcode17 == 0x0002B) return "XOR";
        if (opcode17 == 0x0002E) return "SLL.W";
        if (opcode17 == 0x0002F) return "SRL.W";
        if (opcode17 == 0x00030) return "SRA.W";
        if (opcode17 == 0x0001C) return "MUL.W";
        if (opcode17 == 0x00021) return "DIV.W";
        if (opcode17 == 0x00023) return "MOD.W";
        
        // 2RI12型指令
        if (opcode10 == 0x00A) return "ADDI.W";
        if (opcode10 == 0x00B) return "ADDI.D";
        if (opcode10 == 0x00D) return "ANDI";
        if (opcode10 == 0x00E) return "ORI";
        if (opcode10 == 0x00F) return "XORI";
        
        // 移位指令
        if (opcode17 == 0x00410) return "SLLI.W";
        if (opcode17 == 0x00411) return "SLLI.D";
        if (opcode17 == 0x00448) return "SRLI.W";
        if (opcode17 == 0x00449) return "SRLI.D";
        if (opcode17 == 0x00488) return "SRAI.W";
        if (opcode17 == 0x00489) return "SRAI.D";
        
        // 位操作指令
        if (opcode10 == 0x002) return "BSTRINS.W";
        if (opcode10 == 0x003) return "BSTRINS.D";
        if (opcode10 == 0x006) return "BSTRPICK.W";
        if (opcode10 == 0x007) return "BSTRPICK.D";
        
        // 访存指令
        if (opcode10 == 0x0A0) return "LD.B";
        if (opcode10 == 0x0A1) return "LD.H";
        if (opcode10 == 0x0A2) return "LD.W";
        if (opcode10 == 0x0A3) return "LD.D";
        if (opcode10 == 0x0A4) return "ST.B";
        if (opcode10 == 0x0A5) return "ST.H";
        if (opcode10 == 0x0A6) return "ST.W";
        if (opcode10 == 0x0A7) return "ST.D";
        
        // 分支指令
        if (opcode == 0x16) return "BEQ";
        if (opcode == 0x17) return "BNE";
        if (opcode == 0x18) return "BLT";
        if (opcode == 0x19) return "BGE";
        if (opcode == 0x1A) return "BLTU";
        if (opcode == 0x1B) return "BGEU";
        
        // 跳转指令
        if (opcode == 0x14) return "B";
        if (opcode == 0x15) return "BL";
        
        return "UNKNOWN";
    }
    
    /**
     * 打印控制信号（用于调试）
     */
    public static String printControlSignals(ControlSignals signals) {
        StringBuilder sb = new StringBuilder();
        sb.append("Control Signals:\n");
        sb.append("  ALU_OP:    ").append(signals.getAluOp()).append("\n");
        sb.append("  MEM_READ:  ").append(signals.isMemRead()).append("\n");
        sb.append("  MEM_WRITE: ").append(signals.isMemWrite()).append("\n");
        sb.append("  REG_WRITE: ").append(signals.isRegWrite()).append("\n");
        sb.append("  WB_SEL:    ").append(signals.getWbSel()).append("\n");
        sb.append("  ALU_SRC:   ").append(signals.isAluSrc()).append("\n");
        sb.append("  BRANCH:    ").append(signals.isBranch()).append("\n");
        sb.append("  JUMP:      ").append(signals.isJump()).append("\n");
        return sb.toString();
    }
}
