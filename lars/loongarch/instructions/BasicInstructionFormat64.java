package lars.loongarch.instructions;

public class BasicInstructionFormat64 {
    // 2R型指令
    public static final BasicInstructionFormat64 TWO_R_TYPE = new BasicInstructionFormat64();

    // 3R型指令
    public static final BasicInstructionFormat64 THREE_R_TYPE = new BasicInstructionFormat64();

    // 2RI12型指令
    public static final BasicInstructionFormat64 TWO_R_I12_TYPE = new BasicInstructionFormat64();

    // 2RI16型指令
    public static final BasicInstructionFormat64 TWO_R_I16_TYPE = new BasicInstructionFormat64();

    //位操作指令格式（BSTRINS, BSTRPICK等）
    public static final BasicInstructionFormat64 BIT_FIELD_TYPE = new BasicInstructionFormat64();

    private BasicInstructionFormat64() {}
}
