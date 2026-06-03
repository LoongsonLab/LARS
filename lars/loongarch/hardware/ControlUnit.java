package lars.loongarch.hardware;

public class ControlUnit {
    // 控制信号
    private boolean regWrite;     // 是否在WB阶段将数据写回寄存器堆
    private boolean memRead;      // 是否在MEM阶段发起内存读请求
    private boolean memWrite;     // 是否在MEM阶段发起内存写请求
    private boolean aluSrc;       // 选择 ALU 的第二个操作数来源
    private int aluOp;            // 指定 ALU 的具体操作
    private boolean pcSrc;        // 选择 PC 的下一个值来源
    private boolean memtoReg;     // 选择写回寄存器的数据来源
    

    
    public ControlUnit() {
        // 初始化控制信号为默认值
        reset();
    }
    
    //重置所有控制信号为默认值
    public void reset() {
        regWrite = false;
        memRead = false;
        memWrite = false;
        aluSrc = false;
        aluOp = 0;
        pcSrc = false;
        memtoReg = false;
    }
    
    /**
     * 根据Opcode和Funct生成控制信号
     * 
     * @param opcode 指令的操作码
     * @param funct  指令的功能码
     */
    public void generateControlSignals(int opcode, int funct) {
        // 重置控制信号
        reset();
        
        // R型指令（add.d, sub.d, slt, sltu, and, or, xor等）
        if ((opcode & 0x7F000000) == 0x00000000) {
            regWrite = true;     // 写回寄存器
            memRead = false;      // 不读内存
            memWrite = false;     // 不写内存
            aluSrc = false;       // ALU第二个操作数来自寄存器
            aluOp = funct;        // ALU操作由funct决定
            pcSrc = false;        // PC+4
            memtoReg = false;     // 写回数据来自ALU
        }
        // I型指令（addi.w, slti, sltui, andi, ori, xori等）

        else if ((opcode & 0x7F000000) == 0x00400000) {
            regWrite = true;     // 写回寄存器
            memRead = false;      // 不读内存
            memWrite = false;     // 不写内存
            aluSrc = true;        // ALU第二个操作数来自立即数
            aluOp = opcode;       // ALU操作由opcode决定
            pcSrc = false;        // PC+4
            memtoReg = false;     // 写回数据来自ALU
        }
        // 加载指令（ld.w, ld.d等）
        else if ((opcode & 0x7F000000) == 0x08000000) {
            regWrite = true;     // 写回寄存器
            memRead = true;       // 读内存
            memWrite = false;     // 不写内存
            aluSrc = true;        // ALU第二个操作数来自立即数
            aluOp = 0;            // ALU执行加法
            pcSrc = false;        // PC+4
            memtoReg = true;      // 写回数据来自内存
        }
        // 存储指令（st.w, st.d等）
        else if ((opcode & 0x7F000000) == 0x10000000) {
            regWrite = false;    // 不写回寄存器
            memRead = false;      // 不读内存
            memWrite = true;      // 写内存
            aluSrc = true;        // ALU第二个操作数来自立即数
            aluOp = 0;            // ALU执行加法
            pcSrc = false;        // PC+4
            memtoReg = false;     // 不需要写回数据
        }
        // 分支指令（beq, bne等）
        else if ((opcode & 0x7F000000) == 0x18000000) {
            regWrite = false;    // 不写回寄存器
            memRead = false;      // 不读内存
            memWrite = false;     // 不写内存
            aluSrc = false;       // ALU第二个操作数来自寄存器
            aluOp = 1;            // ALU执行减法
            pcSrc = true;         // 可能跳转到分支目标
            memtoReg = false;     // 不需要写回数据
        }
        // 跳转指令（j, jal等）
        else if ((opcode & 0x7F000000) == 0x20000000) {
            regWrite = true;     // 写回寄存器（如jal需要保存返回地址）
            memRead = false;      // 不读内存
            memWrite = false;     // 不写内存
            aluSrc = false;       // ALU第二个操作数来自寄存器
            aluOp = 0;            // ALU操作
            pcSrc = true;         // 跳转到目标地址
            memtoReg = false;     // 写回数据来自PC+4
        }
        // 其他指令类型
        else {
            regWrite = true;     // 大多数指令需要写回寄存器
            memRead = false;      // 不读内存
            memWrite = false;     // 不写内存
            aluSrc = true;        // 操作数来自立即数
            aluOp = opcode;       // ALU操作由opcode决定
            pcSrc = false;        // PC+4
            memtoReg = false;     // 写回数据来自ALU
        }
    }
    
    // Getter方法
    public boolean isRegWrite() {
        return regWrite;
    }
    
    public boolean isMemRead() {
        return memRead;
    }
    
    public boolean isMemWrite() {
        return memWrite;
    }
    
    public boolean isAluSrc() {
        return aluSrc;
    }
    
    public int getAluOp() {
        return aluOp;
    }
    
    public boolean isPcSrc() {
        return pcSrc;
    }
    
    public boolean isMemtoReg() {
        return memtoReg;
    }
}