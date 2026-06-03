package lars.web;

import lars.Globals;
import lars.ProgramStatement;
import lars.loongarch.instructions.BasicInstruction;
import lars.loongarch.instructions.BasicInstructionFormat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 与 {@link lars.tools.LoongArchXray#setUpInstructionInfo} 中 instructionCode 子串划分一致，
 * 用于 Web API 返回与桌面 X-Ray 工具相同的 opcode / rj / rd / immediate（或 rk、offset 等）01 码。
 */
public final class LoongArchXrayGuiFields {

    public String format;
    /** 高位在前的 32 位 0/1 */
    public String bits32;
    /** 与 {@link #immediateFieldLabel} 及 GUI 一致的四个语义字段（I26 时 rj/rd 可能为空串） */
    public String opcode;
    public String rj;
    public String rd;
    public String immediate;
    /** 第四段在 GUI 中的含义：immediate / rk / offset / imm20 等 */
    public String immediateFieldLabel;

    /** 横向位图从左到右的分段（与 GUI 绘制顺序一致） */
    public List<Segment> segments = new ArrayList<>();

    public static final class Segment {
        public String label;
        public int start;
        public int len;
        public String colorKey;

        public Segment(String label, int start, int len, String colorKey) {
            this.label = label;
            this.start = start;
            this.len = len;
            this.colorKey = colorKey;
        }
    }

    /**
     * @param instrWord 32 位指令字
     * @param st        当前 PC 处的语句，可为 null（仅按机器码推断）
     */
    public static LoongArchXrayGuiFields compute(int instrWord, ProgramStatement st) {
        String bits32 = String.format("%32s", Integer.toBinaryString(instrWord)).replace(' ', '0');
        BasicInstructionFormat fmt = resolveFormat(instrWord, st);
        return build(bits32, fmt);
    }

    /** 仅根据机器码推断格式（用于 /fields?hex= ） */
    public static LoongArchXrayGuiFields computeFromWordOnly(int instrWord) {
        return compute(instrWord, null);
    }

    private static BasicInstructionFormat resolveFormat(int instrWord, ProgramStatement st) {
        BasicInstructionFormat fmt = null;
        if (st != null && st.getInstruction() instanceof BasicInstruction) {
            fmt = ((BasicInstruction) st.getInstruction()).getInstructionFormat();
        }
        if (fmt == null && Globals.instructionSet != null) {
            BasicInstruction bi = Globals.instructionSet.findByBinaryCode(instrWord);
            if (bi != null) {
                fmt = bi.getInstructionFormat();
            }
        }
        if (fmt != null) {
            return fmt;
        }
        return inferFormatFromBits(String.format("%32s", Integer.toBinaryString(instrWord)).replace(' ', '0'));
    }

    private static BasicInstructionFormat inferFormatFromBits(String bits) {
        String op31_22 = bits.substring(0, 10);
        String op31_26 = bits.substring(0, 6);
        if ("0000000001".equals(op31_22) || "0000000010".equals(op31_22) || "0000000011".equals(op31_22)) {
            return BasicInstructionFormat.THREE_R_TYPE;
        }
        if (op31_22.startsWith("0000001")) {
            return BasicInstructionFormat.TWO_R_I12_TYPE;
        }
        if (op31_22.startsWith("00010")) {
            return BasicInstructionFormat.ONE_R_I20_TYPE;
        }
        if ("010100".equals(op31_26) || "010101".equals(op31_26)) {
            return BasicInstructionFormat.I26_TYPE;
        }
        if (Arrays.asList("010110", "010111", "011000", "011001", "011010", "011011", "011100", "011101").contains(op31_26)) {
            return BasicInstructionFormat.TWO_R_I16_BRANCH_TYPE;
        }
        if (op31_22.startsWith("01011")) {
            return BasicInstructionFormat.JUMP_TYPE;
        }
        return BasicInstructionFormat.THREE_R_TYPE;
    }

    private static LoongArchXrayGuiFields build(String bits, BasicInstructionFormat format) {
        LoongArchXrayGuiFields out = new LoongArchXrayGuiFields();
        out.bits32 = bits;
        // 与 LoongArchXray：B/BL 在 JUMP 之后单独分支（01010[01]）
        if (bits.length() >= 6 && bits.substring(0, 6).matches("01010[01]")) {
            i26(out, bits);
            return out;
        }
        // 与 setUpInstructionInfo 的 if-else 链一致
        if (format == BasicInstructionFormat.THREE_R_TYPE) {
            threeR(out, bits);
        } else if (format == BasicInstructionFormat.TWO_R_I12_TYPE) {
            twoRi12(out, bits);
        } else if (format == BasicInstructionFormat.JUMP_TYPE) {
            jump(out, bits);
        } else if (format == BasicInstructionFormat.TWO_R_I16_BRANCH_TYPE) {
            branch16(out, bits);
        } else if (format == BasicInstructionFormat.ONE_R_I20_TYPE) {
            oneRi20(out, bits);
        } else if (format == BasicInstructionFormat.I26_TYPE) {
            i26(out, bits);
            return out;
        } else {
            twoRi12(out, bits);
            out.format = "TWO_R_I12_TYPE";
            return out;
        }
        out.format = formatToString(format);
        return out;
    }

    private static String formatToString(BasicInstructionFormat f) {
        if (f == BasicInstructionFormat.THREE_R_TYPE) return "THREE_R_TYPE";
        if (f == BasicInstructionFormat.TWO_R_I12_TYPE) return "TWO_R_I12_TYPE";
        if (f == BasicInstructionFormat.JUMP_TYPE) return "JUMP_TYPE";
        if (f == BasicInstructionFormat.TWO_R_I16_BRANCH_TYPE) return "TWO_R_I16_BRANCH_TYPE";
        if (f == BasicInstructionFormat.ONE_R_I20_TYPE) return "ONE_R_I20_TYPE";
        if (f == BasicInstructionFormat.I26_TYPE) return "I26_TYPE";
        return "UNKNOWN";
    }

    /** GUI：opcode, rk, rj, rd — Web 四元组：opcode, rj, rd，第四段为 rk 的 01 码 */
    private static void threeR(LoongArchXrayGuiFields o, String b) {
        o.opcode = b.substring(0, 17);
        o.rj = b.substring(22, 27);
        o.rd = b.substring(27, 32);
        o.immediate = b.substring(17, 22);
        o.immediateFieldLabel = "rk";
        o.segments.add(new Segment("opcode", 0, 17, "blue"));
        o.segments.add(new Segment("rk", 17, 5, "green"));
        o.segments.add(new Segment("rj", 22, 5, "orange"));
        o.segments.add(new Segment("rd", 27, 5, "purple"));
    }

    /** GUI：opcode, immediate, rj, rd */
    private static void twoRi12(LoongArchXrayGuiFields o, String b) {
        o.opcode = b.substring(0, 10);
        o.immediate = b.substring(10, 22);
        o.rj = b.substring(22, 27);
        o.rd = b.substring(27, 32);
        o.immediateFieldLabel = "immediate";
        o.segments.add(new Segment("opcode", 0, 10, "blue"));
        o.segments.add(new Segment("immediate", 10, 12, "purple"));
        o.segments.add(new Segment("rj", 22, 5, "green"));
        o.segments.add(new Segment("rd", 27, 5, "orange"));
    }

    /** GUI：opcode, offset, rj, rd */
    private static void jump(LoongArchXrayGuiFields o, String b) {
        o.opcode = b.substring(0, 6);
        o.immediate = b.substring(6, 22);
        o.rj = b.substring(22, 27);
        o.rd = b.substring(27, 32);
        o.immediateFieldLabel = "offset";
        o.segments.add(new Segment("opcode", 0, 6, "blue"));
        o.segments.add(new Segment("offset", 6, 16, "purple"));
        o.segments.add(new Segment("rj", 22, 5, "green"));
        o.segments.add(new Segment("rd", 27, 5, "orange"));
    }

    /** B/BL：opcode + 26 位 offset；Web 四元组 rj/rd 空，第四段为 26 位 offset */
    private static void i26(LoongArchXrayGuiFields o, String b) {
        o.opcode = b.substring(0, 6);
        o.rj = "";
        o.rd = "";
        o.immediate = b.substring(6, 32);
        o.immediateFieldLabel = "offset";
        o.format = "I26_TYPE";
        o.segments.add(new Segment("opcode", 0, 6, "blue"));
        o.segments.add(new Segment("off[25:16]", 6, 10, "green"));
        o.segments.add(new Segment("off[15:6]", 16, 10, "orange"));
        o.segments.add(new Segment("off[5:0]", 26, 6, "purple"));
    }

    /** 条件分支：opcode, si16, rj, rd */
    private static void branch16(LoongArchXrayGuiFields o, String b) {
        o.opcode = b.substring(0, 6);
        o.immediate = b.substring(6, 22);
        o.rj = b.substring(22, 27);
        o.rd = b.substring(27, 32);
        o.immediateFieldLabel = "si16";
        o.segments.add(new Segment("opcode", 0, 6, "blue"));
        o.segments.add(new Segment("si16", 6, 16, "purple"));
        o.segments.add(new Segment("rj", 22, 5, "green"));
        o.segments.add(new Segment("rd", 27, 5, "orange"));
    }

    /** GUI：opcode, imm 20, rd — Web：rj 空，第四段为 20 位立即数 */
    private static void oneRi20(LoongArchXrayGuiFields o, String b) {
        o.opcode = b.substring(0, 7);
        o.rj = "";
        o.rd = b.substring(27, 32);
        o.immediate = b.substring(7, 27);
        o.immediateFieldLabel = "imm";
        o.segments.add(new Segment("opcode", 0, 7, "blue"));
        o.segments.add(new Segment("imm[19:10]", 7, 10, "green"));
        o.segments.add(new Segment("imm[9:0]", 17, 10, "orange"));
        o.segments.add(new Segment("rd", 27, 5, "purple"));
    }
}
