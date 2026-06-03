package lars.loongarch.hardware;

public class ControlSignals {
    public enum AluOp {
        ADD,        //加法
        SUB,        //减法
        AND,        //与
        OR,         //或
        XOR,        //异或
        SLL,        //逻辑左移
        SRL,        //逻辑右移
        SRA,        //算法右移
        MUL,        //乘法
        DIV,        //除法
        MOD,        //取模
        BSTRINS,    //位段插入
        BSTRPICK,   //位段提取
        PASS_A,     //直通A
        PASS_B,     //直通B
    }

    public enum WbSel {
        ALU_RESULT,     //ALU结果
        MEM_DATA,       //内存数据
        PC_PLUS_4       //PC+4
    }

    private AluOp aluOp;
    private boolean memRead;
    private boolean memWrite;
    private boolean regWrite;
    private  WbSel wbSel;
    private boolean branch;
    private boolean jump;
    private boolean aluSrc;

    public ControlSignals() {
        this.aluOp = AluOp.ADD;
        this.memRead = false;
        this.memWrite = false;
        this.regWrite = false;
        this.wbSel = WbSel.ALU_RESULT;
        this.branch = false;
        this.jump = false;
        this.aluSrc = false;
    }

    // Getters and Setters

    public AluOp getAluOp() {
        return aluOp;
    }

    public void setAluOp(AluOp aluOp) {
        this.aluOp = aluOp;
    }

    public boolean isMemRead() {
        return memRead;
    }

    public void setMemRead(boolean memRead) {
        this.memRead = memRead;
    }

    public boolean isMemWrite() {
        return memWrite;
    }

    public void setMemWrite(boolean memWrite) {
        this.memWrite = memWrite;
    }

    public boolean isRegWrite() {
        return regWrite;
    }

    public void setRegWrite(boolean regWrite) {
        this.regWrite = regWrite;
    }

    public WbSel getWbSel() {
        return wbSel;
    }

    public void setWbSel(WbSel wbSel) {
        this.wbSel = wbSel;
    }

    public boolean isBranch() {
        return branch;
    }

    public void setBranch(boolean branch) {
        this.branch = branch;
    }

    public boolean isJump() {
        return jump;
    }

    public void setJump(boolean jump) {
        this.jump = jump;
    }

    public boolean isAluSrc() {
        return aluSrc;
    }

    public void setAluSrc(boolean aluSrc) {
        this.aluSrc = aluSrc;
    }
}
