package lars.loongarch.instructions;

import lars.simulator.*;
import lars.loongarch.hardware.*;
import lars.loongarch.instructions.syscalls.*;
import lars.*;

import java.awt.geom.Line2D;
import java.math.RoundingMode;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.util.*;
import java.io.*;
import lars.loongarch.instructions.Instruction;

/*
Copyright (c) 2003-2013,  Pete Sanderson and Kenneth Vollmar

Developed by Pete Sanderson (psanderson@otterbein.edu)
and Kenneth Vollmar (kenvollmar@missouristate.edu)

Permission is hereby granted, free of charge, to any person obtaining 
a copy of this software and associated documentation files (the 
"Software"), to deal in the Software without restriction, including 
without limitation the rights to use, copy, modify, merge, publish, 
distribute, sublicense, and/or sell copies of the Software, and to 
permit persons to whom the Software is furnished to do so, subject 
to the following conditions:

The above copyright notice and this permission notice shall be 
included in all copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, 
EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF 
MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. 
IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR 
ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF 
CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION 
WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.

(MIT license, http://www.opensource.org/licenses/mit-license.html)
*/

/**
 * The list of Instruction objects, each of which represents a LoongArch instruction.
 * The instruction may either be basic (translates into binary machine code) or
 * extended (translates into sequence of one or more basic instructions).
 *
 * @author Pete Sanderson and Ken Vollmar
 * @version August 2003-5
 */

public class InstructionSet {
   private ArrayList instructionList;
   private ArrayList opcodeMatchMaps;
   private SyscallLoader syscallLoader;
   private static boolean llBit;
   private static long llAddress;

   /**
    * Creates a new InstructionSet object.
    */
   public InstructionSet() {
      instructionList = new ArrayList();

   }

   /**
    * Retrieve the current instruction set.
    */
   public ArrayList getInstructionList() {
      return instructionList;

   }

   /**
    * Adds all instructions to the set. A given extended instruction may have
    * more than one Instruction object, depending on how many formats it can have.
    *
    * @see Instruction
    * @see BasicInstruction
    * @see ExtendedInstruction
    */
   @SuppressWarnings("unchecked")
   public void populate() {
      /*
       * Here is where the parade begins. Every instruction is added to the set here.
       */
      //

      // //////////////////////////////////// BASIC INSTRUCTIONS START HERE
      // ////////////////////////////////


       instructionList.add(
               new BasicInstruction("add.w $t1,$t2,$t3",
                       "Addition without overflow : set $t1 to ($t2 add  $t3) no overflow",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000000100000 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               int t2 = (int)RegisterFile64.getValue((int)operands[2]);
                               int t1 = (int)RegisterFile64.getValue((int)operands[1]);
                               int sum = t1 + t2;

                               RegisterFile64.updateRegister((int)operands[0], (long)sum);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("add.d $t1,$t2,$t3",
                       "64-bit Addition without overflow : set $t1 to ($t2 add  $t3) no overflow",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000000100001 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long A = RegisterFile64.getValue((int)operands[1]);
                               long B = RegisterFile64.getValue((int)operands[2]);
                               
                               long result = A + B;
                               RegisterFile64.updateRegister((int)operands[0], result);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("sub.w $t1,$t2,$t3",
                       "substruction without overflow : set $t1 to ($t2 sub  $t3) no overflow",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000000100010 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               int t2 = (int)RegisterFile64.getValue((int)operands[2]);
                               int t1 = (int)RegisterFile64.getValue((int)operands[1]);

                               int sub = t1 - t2;
                               RegisterFile64.updateRegister((int)operands[0], (long)sub);
                           }
                       }));

      instructionList.add(
            new BasicInstruction("sub.d $t1,$t2,$t3",
                  "Substruction without overflow : set $t1 to ($t2 sub  $t3) no overflow",
                  BasicInstructionFormat.THREE_R_TYPE,
                  "00000000000100011 ccccc bbbbb aaaaa",
                  new SimulationCode() {
                     public void simulate(ProgramStatement statement) throws ProcessingException {
                        long[] operands = statement.getOperands();
                        long A = RegisterFile64.getValue((int)operands[1]);
                        long B = RegisterFile64.getValue((int)operands[2]);

                        long result = A - B;
                        RegisterFile64.updateRegister((int)operands[0], result);
                     }
                  }));

       instructionList.add(
            new BasicInstruction("slt $t1,$t2,$t3",
                  "Set less than : If $t2 is less than $t3, then set $t1 to 1 else set $t1 to 0",
                  BasicInstructionFormat.THREE_R_TYPE,
                  "00000000000100100 ccccc bbbbb aaaaa",
                  new SimulationCode() {
                     public void simulate(ProgramStatement statement) throws ProcessingException {
                        long[] operands = statement.getOperands();
                        long t1 = RegisterFile64.getValue((int)operands[1]);
                        long t2 = RegisterFile64.getValue((int)operands[2]);

                        int slt = (t1 < t2) ? 1 : 0;
                        RegisterFile64.updateRegister((int)operands[0], (long)slt);
                     }
                  }));


       instructionList.add(
              new BasicInstruction("sltu $t1,$t2,$t3",
                    "Set less than unsigned : If $t2 is less than $t3 using unsigned comparision, then set $t1 to 1 else set $t1 to 0",
                    BasicInstructionFormat.THREE_R_TYPE,
                    "00000000000100101 ccccc bbbbb aaaaa",
                    new SimulationCode() {
                       public void simulate(ProgramStatement statement) throws ProcessingException {
                          long[] operands = statement.getOperands();
                          long t1 = RegisterFile64.getValue((int)operands[1]) & 0xFFFFFFFFFFFFFFFFL;
                          long t2 = RegisterFile64.getValue((int)operands[2]) & 0xFFFFFFFFFFFFFFFFL;

                          int sltu = Long.compareUnsigned(t1, t2) < 0 ? 1 : 0;
                          RegisterFile64.updateRegister((int)operands[0], (long)sltu);
                       }
                    }));

      // Tokenlist :<OPERATOR addi.w> <REGISTER_NAME ><REGISTER_NAME><INTEGER_16>
      instructionList.add(
            new BasicInstruction("addi.w $t1,$t2,-1000",
                  "Addition without overflow : set $t1 to ($t2 add  $t3) no overflow",
                  BasicInstructionFormat.TWO_R_I12_TYPE,
                  "0000001010 cccccccccccc bbbbb aaaaa",
                  new SimulationCode() {
                     public void simulate(ProgramStatement statement) throws ProcessingException {
                        long[] operands = statement.getOperands();
                        int t2 = (int)operands[2];
                        int t1 = (int)RegisterFile64.getValue((int)operands[1]);

                        int sum = t1 + t2;
                        RegisterFile64.updateRegister((int)operands[0], (long)sum);
                     }
                  }));

       instructionList.add(
               new BasicInstruction("addi.d $t1,$t2,-1000",
                       "Addition without overflow : set $t1 to ($t2 add  $t3) no overflow",
                       BasicInstructionFormat.TWO_R_I12_TYPE,
                       "0000001011 cccccccccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long t2 = operands[2];
                               long t1 = RegisterFile64.getValue((int)operands[1]);

                               long sum = t1 + t2;
                               RegisterFile64.updateRegister((int)operands[0], sum);
                           }
                       }));


       instructionList.add(
               new BasicInstruction("lu12i.w $t1,-100000",
                       "Load upper immediate : Set high-order 20 bits of $t1 to 20-bit immediate and low-order 12 bits to 0",
                       BasicInstructionFormat.ONE_R_I20_TYPE,
                       "0001010 bbbbbbbbbbbbbbbbbbbb  aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long imm20 = operands[1];
                               long res = signExtend(imm20, 20) << 12;
                               RegisterFile64.updateRegister((int)operands[0], res);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("lu12i.d $t1,-100000",
                       "Load upper immediate doubleword : Set bits 31:12 of $t1 from 20-bit immediate and sign-extend the result",
                       BasicInstructionFormat.ONE_R_I20_TYPE,
                       "0001010 bbbbbbbbbbbbbbbbbbbb  aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long imm20 = operands[1];
                               long res = signExtend(imm20, 20) << 12;
                               RegisterFile64.updateRegister((int)operands[0], res);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("lu32i.d $t1,-100000",
                       "Load upper immediate doubleword : Set bits 51:32 of $t1 from 20-bit immediate while preserving low 32 bits",
                       BasicInstructionFormat.ONE_R_I20_TYPE,
                       "0001011 bbbbbbbbbbbbbbbbbbbb  aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long imm20 = operands[1];
                               long low32 = RegisterFile64.getValue((int)operands[0]) & 0xFFFFFFFFL;
                               long res = (imm20 << 32) | low32;
                               RegisterFile64.updateRegister((int)operands[0], res);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("lu52i.d $t1,$t2,-1000",
                       "Load upper immediate doubleword : Set bits 63:52 of $t1 from 12-bit immediate while preserving low 52 bits of $t2",
                       BasicInstructionFormat.TWO_R_I12_TYPE,
                       "0000001100 cccccccccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long src = RegisterFile64.getValue((int)operands[1]) & 0x000FFFFFFFFFFFFFL;
                               long imm12 = operands[2] & 0xFFFL;
                               long res = (imm12 << 52) | src;
                               RegisterFile64.updateRegister((int)operands[0], res);
                           }
                       }));

       /////////////////slt & sltu & slti & sltui & pcaddu12i ///////////////////////////

       instructionList.add(
               new BasicInstruction("slti $t1,$t2,-1000",
                       "Set less than immediate : If $t2 is less than sign-extended 12-bit immediate, then set $t1 to 1 else set $t1 to 0",
                       BasicInstructionFormat.TWO_R_I12_TYPE,
                       "0000001000 cccccccccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long t1 = RegisterFile64.getValue((int)operands[1]);
                               long t2 = operands[2]<<20>>20;

                               int slti = t1 < t2 ? 1 : 0;
                               RegisterFile64.updateRegister((int)operands[0], slti);
                           }
                       }));


       instructionList.add(
               new BasicInstruction("sltui $t1,$t2,-1000",
                       "Set less than immediate unsigned : If $t2 is less than  sign-extended 12-bit immediate using unsigned comparison, then set $t1 to 1 else set $t1 to 0",
                       BasicInstructionFormat.TWO_R_I12_TYPE,
                       "0000001001 cccccccccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long t1 = RegisterFile64.getValue((int)operands[1]);
                               long t2 = operands[2]<<20>>20;

                               int sltui = Long.compareUnsigned(t1, t2) < 0 ? 1 : 0;
                               RegisterFile64.updateRegister((int)operands[0], sltui);
                           }
                       }));


       instructionList.add(
               new BasicInstruction("pcaddu12i $t1,-100000",
                       "Load upper immediate : Set $t1 is 20-bit immediate and low-order 12 bits to 0 plus Program Counter",
                       BasicInstructionFormat.ONE_R_I20_TYPE,
                       "0001110 bbbbbbbbbbbbbbbbbbbb  aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long t1 = RegisterFile64.getValue((int)operands[1]);
                               long t2 = t1 << 12;

                               long res = t1 + RegisterFile64.getProgramCounter();
                               RegisterFile64.updateRegister((int)operands[0], (int)res);
                           }
                       }));


       ///////////////////////and & or & nor & xor //////////////////////////////

       instructionList.add(
               new BasicInstruction("and $t1,$t2,$t3",
                       "Bitwise AND : Set $t1 to bitwise AND of $t2 and $t3",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000000101001 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long t1 =  RegisterFile64.getValue((int)operands[1]);
                               long t2 = RegisterFile64.getValue((int)operands[2]);

                               long and = t1 & t2;
                               RegisterFile64.updateRegister((int)operands[0], and);
                           }
                       }));


       instructionList.add(
               new BasicInstruction("or $t1,$t2,$t3",
                       "Bitwise OR : Set $t1 to bitwise OR of $t2 and $t3",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000000101010 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long t1 =  RegisterFile64.getValue((int)operands[1]);
                               long t2 =  RegisterFile64.getValue((int)operands[2]);

                               long or = t1 | t2;
                               RegisterFile64.updateRegister((int)operands[0], or);
                           }
                       }));


       instructionList.add(
               new BasicInstruction("nor $t1,$t2,$t3",
                       "Bitwise NOR : Set $t1 to bitwise NOR of $t2 and $t3",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000000101000 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long t1 = RegisterFile64.getValue((int)operands[1]);
                               long t2 = RegisterFile64.getValue((int)operands[2]);

                               long nor = ~(t1 | t2);
                               RegisterFile64.updateRegister((int)operands[0], nor);
                           }
                       }));


       instructionList.add(
               new BasicInstruction("xor $t1,$t2,$t3",
                       "Bitwise XOR : Set $t1 to bitwise XOR of $t2 and $t3",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000000101011 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long t1 =  RegisterFile64.getValue((int)operands[1]);
                               long t2 =  RegisterFile64.getValue((int)operands[2]);

                               long xor = t1 ^ t2;
                               RegisterFile64.updateRegister((int)operands[0], xor);
                           }
                       }));


       instructionList.add(
               new BasicInstruction("and.d $t1,$t2,$t3",
                       "64-bit Bitwise AND : Set $t1 to bitwise AND of $t2 and $t3",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000000101001 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long A =RegisterFile64.getValue((int)operands[1]);
                               long B =  RegisterFile64.getValue((int)operands[2]);

                               long result = A & B;
                               RegisterFile64.updateRegister((int)operands[0], result);
                           }
                       }));


       instructionList.add(
               new BasicInstruction("or.d $t1,$t2,$t3",
                       "64-bit Bitwise OR : Set $t1 to bitwise OR of $t2 and $t3",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000000101010 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long A =  RegisterFile64.getValue((int)operands[1]);
                               long B = RegisterFile64.getValue((int)operands[2]);

                               long result = A | B;
                               RegisterFile64.updateRegister((int)operands[0], result);
                           }
                       }));


       instructionList.add(
               new BasicInstruction("nor.d $t1,$t2,$t3",
                       "64-bit Bitwise NOR : Set $t1 to bitwise NOR of $t2 and $t3",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000000101000 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long A =RegisterFile64.getValue((int)operands[1]);
                               long B =  RegisterFile64.getValue((int)operands[2]);

                               long result = ~(A | B);
                               RegisterFile64.updateRegister((int)operands[0], result);
                           }
                       }));


       instructionList.add(
               new BasicInstruction("xor.d $t1,$t2,$t3",
                       "64-bit Bitwise XOR : Set $t1 to bitwise XOR of $t2 and $t3",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000000101011 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long A =  RegisterFile64.getValue((int)operands[1]);
                               long B = RegisterFile64.getValue((int)operands[2]);

                               long result = A ^ B;
                               RegisterFile64.updateRegister((int)operands[0], result);
                           }
                       }));


       /////////////////////////////andi & ori & xori /////////////////////////////

       instructionList.add(
               new BasicInstruction("andi $t1,$t2,1000",
                       "Bitwise AND immediate : Set $t1 to bitwise AND of $t2 and zero-extended 12-bit immediate",
                       BasicInstructionFormat.TWO_R_I12_TYPE,
                       "0000001101 cccccccccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long t1 = RegisterFile64.getValue((int)operands[1]);
                               long t2 = operands[2] & 0x00000FFF;

                               long andi = t1 & t2;
                               RegisterFile64.updateRegister((int)operands[0], andi);
                           }
                       }));


       instructionList.add(
               new BasicInstruction("ori $t1,$t2,1000",
                       "Bitwise OR immediate : Set $t1 to bitwise OR of $t2 and zero-extended 12-bit immediate",
                       BasicInstructionFormat.TWO_R_I12_TYPE,
                       "0000001110 cccccccccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long t1 = RegisterFile64.getValue((int)operands[1]);
                               long t2 = operands[2] & 0x00000FFF;

                               long ori = t1 | t2;
                               RegisterFile64.updateRegister((int)operands[0], ori);
                           }
                       }));


       instructionList.add(
               new BasicInstruction("xori $t1,$t2,1000",
                       "Bitwise XOR immediate : Set $t1 to bitwise XOR of $t2 and zero-extended 12-bit immediate",
                       BasicInstructionFormat.TWO_R_I12_TYPE,
                       "0000001111 cccccccccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long t1 = RegisterFile64.getValue((int)operands[1]);
                               long t2 = operands[2] & 0x00000FFF;

                               long xori = t1 ^ t2;
                               RegisterFile64.updateRegister((int)operands[0], xori);
                           }
                       }));


       //////////////////////////mul & mulh & mulh.wu & div & div.wu & mod & mod.wu ////////////////////////////////

       instructionList.add(
               new BasicInstruction("mul.w $t1,$t2,$t3",
                       "Multiplication without overflow : set $t1 to ($t2 mul  $t3) no overflow",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000000111000 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long t1 = RegisterFile64.getValue((int)operands[1]);
                               long t2 =  RegisterFile64.getValue((int)operands[2]);

                               long mul = t1 * t2;
                               RegisterFile64.updateRegister((int)operands[0], (int) mul);
                           }
                       }));


       instructionList.add(
               new BasicInstruction("mulh.w $t1,$t2,$t3",
                       "Multiplication high without overflow : set $t1 to ($t2 mulh  $t3) no overflow",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000000111001 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long t1 = RegisterFile64.getValue((int)operands[1]);
                               long t2 =  RegisterFile64.getValue((int)operands[2]);

                               long result = t1 * t2;
                               int mul = (int)(result>>32);
                               RegisterFile64.updateRegister((int)operands[0], mul);
                           }
                       }));


       instructionList.add(
               new BasicInstruction("mulh.wu $t1,$t2,$t3",
                       "Multiplication high unsigned without overflow : set $t1 to ($t2 mulhu  $t3) no overflow",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000000111010 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long t1 =  RegisterFile64.getValue((int)operands[1]);
                               long t2 =RegisterFile64.getValue((int)operands[2]);

                               long mul = (t1 & 0xFFFFFFFFL) * (t2 & 0xFFFFFFFFL);
                               RegisterFile64.updateRegister((int)operands[0], (int)(mul>>32));
                           }
                       }));

       instructionList.add(
               new BasicInstruction("mul.d $t1,$t2,$t3",
                       "64-bit Multiplication without overflow : set $t1 to ($t2 mul  $t3) no overflow",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000000111011 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long t1 = RegisterFile64.getValue((int)operands[1]);
                               long t2 = RegisterFile64.getValue((int)operands[2]);

                               long mul = t1 * t2;
                               RegisterFile64.updateRegister((int)operands[0], mul);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("mulh.d $t1,$t2,$t3",
                       "64-bit Multiplication high without overflow : set $t1 to ($t2 mulh  $t3) no overflow",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000000111100 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long t1 = RegisterFile64.getValue((int)operands[1]);
                               long t2 = RegisterFile64.getValue((int)operands[2]);

                               BigInteger bigT1 = BigInteger.valueOf(t1);
                               BigInteger bigT2 = BigInteger.valueOf(t2);
                               BigInteger result = bigT1.multiply(bigT2);
                               long mul = result.shiftRight(64).longValue();
                               RegisterFile64.updateRegister((int)operands[0], mul);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("mulh.du $t1,$t2,$t3",
                       "64-bit Multiplication high unsigned without overflow : set $t1 to ($t2 mulhu  $t3) no overflow",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000000111101 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long t1 = RegisterFile64.getValue((int)operands[1]);
                               long t2 = RegisterFile64.getValue((int)operands[2]);

                               BigInteger bigT1 = new BigInteger(1, java.nio.ByteBuffer.allocate(8).putLong(t1).array());
                               BigInteger bigT2 = new BigInteger(1, java.nio.ByteBuffer.allocate(8).putLong(t2).array());
                               BigInteger result = bigT1.multiply(bigT2);
                               long mul = result.shiftRight(64).longValue();
                               RegisterFile64.updateRegister((int)operands[0], mul);
                           }
                       }));


       instructionList.add(
               new BasicInstruction("div.w $t1,$t2,$t3",
                       "Division without overflow : set $t1 to ($t2 div  $t3) no overflow",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000001000000 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long t1 = RegisterFile64.getValue((int)operands[1]);
                               long t2 =  RegisterFile64.getValue((int)operands[2]);

                               if (t2 == 0) {
                                   return;
                               }
                               long div = t1 / t2;
                               RegisterFile64.updateRegister((int)operands[0], (int) div);
                           }
                       }));


       instructionList.add(
               new BasicInstruction("div.wu $t1,$t2,$t3",
                       "Division unsigned without overflow: set $t1 to ( $t2 divu  $t3) no overflow",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000001000010 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long t1 =  RegisterFile64.getValue((int)operands[1]);
                               long t2 = RegisterFile64.getValue((int)operands[2]);

                               if (t2 == 0) {
                                   return;
                               }
                               long div = (t1 & 0xFFFFFFFFL) / (t2 & 0xFFFFFFFFL);
                               RegisterFile64.updateRegister((int)operands[0], (int) div);
                           }
                       }));


       instructionList.add(
               new BasicInstruction("mod.w $t1,$t2,$t3",
                       "module without overflow : set $t1 to ($t2 mod  $t3) no overflow",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000001000001 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long t1 =RegisterFile64.getValue((int)operands[1]);
                               long t2 = RegisterFile64.getValue((int)operands[2]);

                               if (t2 == 0) {
                                   return;
                               }
                               long mod = t1 % t2;
                               RegisterFile64.updateRegister((int)operands[0], (int) mod);
                           }
                       }));


       instructionList.add(
               new BasicInstruction("mod.wu $t1,$t2,$t3",
                       "module unsigned without overflow : set $t1 to ($t2 modu  $t3) no overflow",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000001000011 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long t1 =  RegisterFile64.getValue((int)operands[1]);
                               long t2 =  RegisterFile64.getValue((int)operands[2]);

                               if (t2 == 0) {
                                   return;
                               }
                               long modu = (t1 & 0xFFFFFFFFL) % (t2 & 0xFFFFFFFFL);
                               RegisterFile64.updateRegister((int)operands[0], (int) modu);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("div.d $t1,$t2,$t3",
                       "64-bit Division without overflow : set $t1 to ($t2 div  $t3) no overflow",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000001000100 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long t1 = RegisterFile64.getValue((int)operands[1]);
                               long t2 = RegisterFile64.getValue((int)operands[2]);

                               if (t2 == 0) {
                                   return;
                               }
                               long div = t1 / t2;
                               RegisterFile64.updateRegister((int)operands[0], div);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("div.du $t1,$t2,$t3",
                       "64-bit Division unsigned without overflow: set $t1 to ( $t2 divu  $t3) no overflow",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000001000110 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long t1 = RegisterFile64.getValue((int)operands[1]);
                               long t2 = RegisterFile64.getValue((int)operands[2]);

                               if (t2 == 0) {
                                   return;
                               }
                               long div = Long.divideUnsigned(t1, t2);
                               RegisterFile64.updateRegister((int)operands[0], div);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("mod.d $t1,$t2,$t3",
                       "64-bit module without overflow : set $t1 to ($t2 mod  $t3) no overflow",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000001000101 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long t1 = RegisterFile64.getValue((int)operands[1]);
                               long t2 = RegisterFile64.getValue((int)operands[2]);

                               if (t2 == 0) {
                                   return;
                               }
                               long mod = t1 % t2;
                               RegisterFile64.updateRegister((int)operands[0], mod);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("mod.du $t1,$t2,$t3",
                       "64-bit module unsigned without overflow : set $t1 to ($t2 modu  $t3) no overflow",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000001000111 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long t1 = RegisterFile64.getValue((int)operands[1]);
                               long t2 = RegisterFile64.getValue((int)operands[2]);

                               if (t2 == 0) {
                                   return;
                               }
                               long modu = Long.remainderUnsigned(t1, t2);
                               RegisterFile64.updateRegister((int)operands[0], modu);
                           }
                       }));


       /////////////////////////////sll & srl & sra & slli & srli & srai/////////////////////////////////////

       instructionList.add(
               new BasicInstruction("sll.w $t1,$t2,$t3",
                       "Shift left logical variable : Set $t1 to result of shifting $t2 left by number of bits specified by value in low-order 5 bits of $t3",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000000110001 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long t1 = RegisterFile64.getValue((int)operands[1]);
                               long t2 =  RegisterFile64.getValue((int)operands[2]);

                               long sll = t1 << (t2 & 0x0000001F);
                               RegisterFile64.updateRegister((int)operands[0], (int) sll);
                           }
                       }));


       instructionList.add(
               new BasicInstruction("srl.w $t1,$t2,$t3",
                       "Shift right logical variable : Set $t1 to result of shifting $t2 right by number of bits specified by value in low-order 5 bits of $t3",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000000110010 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long t1 = RegisterFile64.getValue((int)operands[1]);
                               long t2 =  RegisterFile64.getValue((int)operands[2]);

                               long srl = (t1 & 0xFFFFFFFFL) >>> (t2 & 0x0000001F);
                               RegisterFile64.updateRegister((int)operands[0], (int) srl);
                           }
                       }));


       instructionList.add(
               new BasicInstruction("sra.w $t1,$t2,$t3",
                       "Shift right arithmetic variable : Set $t1 to result of sign-extended shifting $t2 right by number of bits specified by value in low-order 5 bits of $t3",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000000110011 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long t1 =  RegisterFile64.getValue((int)operands[1]);
                               long t2 = RegisterFile64.getValue((int)operands[2]);

                               long sra = ((t1 << 32) >> 32) >> (t2 & 0x0000001F);
                               RegisterFile64.updateRegister((int)operands[0], (int) sra);
                           }
                       }));


       instructionList.add(
               new BasicInstruction("slli.w $t1,$t2,10",
                       "Shift left logical : Set $t1 to result of shifting $t2 left by number of bits specified by immediate",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000010000001 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long t1 = RegisterFile64.getValue((int)operands[1]);
                               long t2 = operands[2];

                               long slli = t1 << t2;
                               RegisterFile64.updateRegister((int)operands[0], (int) slli);
                           }
                       }));


       instructionList.add(
               new BasicInstruction("srli.w $t1,$t2,10",
                       "Shift right logical : Set $t1 to result of shifting $t2 right by number of bits specified by immediate",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000010001001 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long t1 =  RegisterFile64.getValue((int)operands[1]);
                               long t2 = operands[2];

                               long srli = (t1 & 0xFFFFFFFFL) >>> t2;
                               RegisterFile64.updateRegister((int)operands[0], (int) srli);
                           }
                       }));


       instructionList.add(
               new BasicInstruction("srai.w $t1,$t2,10",
                       "Shift right arithmetic : Set $t1 to result of sign-extended shifting $t2 right by number of bits specified by immediate",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000010010001 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long t1 = RegisterFile64.getValue((int)operands[1]);
                               long t2 = operands[2];

                               long srai = ((t1 << 32) >> 32) >> t2;
                               RegisterFile64.updateRegister((int)operands[0], (int) srai);
                           }
                       }));


       instructionList.add(
               new BasicInstruction("sll.d $t1,$t2,$t3",
                       "64-bit Shift left logical variable : Set $t1 to result of shifting $t2 left by number of bits specified by value in low-order 6 bits of $t3",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000000101110 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long A = RegisterFile64.getValue((int)operands[1]);
                               long B =  RegisterFile64.getValue((int)operands[2]);

                               long result = A << (B & 0x3FL);
                               RegisterFile64.updateRegister((int)operands[0], result);
                           }
                       }));


       instructionList.add(
               new BasicInstruction("srl.d $t1,$t2,$t3",
                       "64-bit Shift right logical variable : Set $t1 to result of shifting $t2 right by number of bits specified by value in low-order 6 bits of $t3",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000000101111 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long A =  RegisterFile64.getValue((int)operands[1]);
                               long B =  RegisterFile64.getValue((int)operands[2]);

                               long result = A >>> (B & 0x3FL);
                               RegisterFile64.updateRegister((int)operands[0], result);
                           }
                       }));


       instructionList.add(
               new BasicInstruction("sra.d $t1,$t2,$t3",
                       "64-bit Shift right arithmetic variable : Set $t1 to result of sign-extended shifting $t2 right by number of bits specified by value in low-order 6 bits of $t3",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000000110000 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long A = RegisterFile64.getValue((int)operands[1]);
                               long B = RegisterFile64.getValue((int)operands[2]);

                               long result = A >> (B & 0x3FL);
                               RegisterFile64.updateRegister((int)operands[0], result);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("slli.d $t1,$t2,32",
                       "64-bit Shift left logical : Set $t1 to result of shifting $t2 left by number of bits specified by immediate",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000010000011 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long t1 = RegisterFile64.getValue((int)operands[1]);
                               long t2 = operands[2] & 0x3FL;

                               long slli = t1 << t2;
                               RegisterFile64.updateRegister((int)operands[0], slli);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("srli.d $t1,$t2,32",
                       "64-bit Shift right logical : Set $t1 to result of shifting $t2 right by number of bits specified by immediate",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000010001011 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long t1 = RegisterFile64.getValue((int)operands[1]);
                               long t2 = operands[2] & 0x3FL;

                               long srli = t1 >>> t2;
                               RegisterFile64.updateRegister((int)operands[0], srli);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("srai.d $t1,$t2,32",
                       "64-bit Shift right arithmetic : Set $t1 to result of sign-extended shifting $t2 right by number of bits specified by immediate",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000010010011 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long t1 = RegisterFile64.getValue((int)operands[1]);
                               long t2 = operands[2] & 0x3FL;

                               long srai = t1 >> t2;
                               RegisterFile64.updateRegister((int)operands[0], srai);
                           }
                       }));


      /////////////////////// Floating Point Instructions //////////////////////////////

       // 基本算术指令 - 单精度
       instructionList.add(
               new BasicInstruction("fadd.s $ft1,$ft2,$ft3",
                       "Single-precision floating-point addition",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000001100000 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               float ft2 = FloatingPointRegisterFile.getSingleValue((int)operands[2]);
                               float ft3 = FloatingPointRegisterFile.getSingleValue((int)operands[1]);
                               
                               float result = ft3 + ft2;
                               // 更新FCSR异常标志
                               FCSR.updateExceptions(ft3, ft2, result, "add");
                               FloatingPointRegisterFile.updateSingleRegister((int)operands[0], result);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fsub.s $ft1,$ft2,$ft3",
                       "Single-precision floating-point subtraction",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000001100001 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               float ft2 = FloatingPointRegisterFile.getSingleValue((int)operands[2]);
                               float ft3 = FloatingPointRegisterFile.getSingleValue((int)operands[1]);
                               
                               float result = ft3 - ft2;
                               // 更新FCSR异常标志
                               FCSR.updateExceptions(ft3, ft2, result, "sub");
                               FloatingPointRegisterFile.updateSingleRegister((int)operands[0], result);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fmul.s $ft1,$ft2,$ft3",
                       "Single-precision floating-point multiplication",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000001100010 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               float ft2 = FloatingPointRegisterFile.getSingleValue((int)operands[2]);
                               float ft3 = FloatingPointRegisterFile.getSingleValue((int)operands[1]);
                               
                               float result = ft3 * ft2;
                               // 更新FCSR异常标志
                               FCSR.updateExceptions(ft3, ft2, result, "mul");
                               FloatingPointRegisterFile.updateSingleRegister((int)operands[0], result);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fdiv.s $ft1,$ft2,$ft3",
                       "Single-precision floating-point division",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000001100011 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               float ft2 = FloatingPointRegisterFile.getSingleValue((int)operands[2]);
                               float ft3 = FloatingPointRegisterFile.getSingleValue((int)operands[1]);
                               
                               float result = ft3 / ft2;
                               // 更新FCSR异常标志
                               FCSR.updateExceptions(ft3, ft2, result, "div");
                               FloatingPointRegisterFile.updateSingleRegister((int)operands[0], result);
                           }
                       }));

       // 基本算术指令 - 双精度
       instructionList.add(
               new BasicInstruction("fadd.d $ft1,$ft2,$ft3",
                       "Double-precision floating-point addition",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000001100100 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               double ft2 = FloatingPointRegisterFile.getDoubleValue((int)operands[2]);
                               double ft3 = FloatingPointRegisterFile.getDoubleValue((int)operands[1]);
                               
                               double result = ft3 + ft2;
                               // 更新FCSR异常标志
                               FCSR.updateExceptions(ft3, ft2, result, "add");
                               FloatingPointRegisterFile.updateDoubleRegister((int)operands[0], result);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fsub.d $ft1,$ft2,$ft3",
                       "Double-precision floating-point subtraction",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000001100101 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               double ft2 = FloatingPointRegisterFile.getDoubleValue((int)operands[2]);
                               double ft3 = FloatingPointRegisterFile.getDoubleValue((int)operands[1]);
                               
                               double result = ft3 - ft2;
                               // 更新FCSR异常标志
                               FCSR.updateExceptions(ft3, ft2, result, "sub");
                               FloatingPointRegisterFile.updateDoubleRegister((int)operands[0], result);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fmul.d $ft1,$ft2,$ft3",
                       "Double-precision floating-point multiplication",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000001100110 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               double ft2 = FloatingPointRegisterFile.getDoubleValue((int)operands[2]);
                               double ft3 = FloatingPointRegisterFile.getDoubleValue((int)operands[1]);
                               
                               double result = ft3 * ft2;
                               // 更新FCSR异常标志
                               FCSR.updateExceptions(ft3, ft2, result, "mul");
                               FloatingPointRegisterFile.updateDoubleRegister((int)operands[0], result);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fdiv.d $ft1,$ft2,$ft3",
                       "Double-precision floating-point division",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000001100111 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               double ft2 = FloatingPointRegisterFile.getDoubleValue((int)operands[2]);
                               double ft3 = FloatingPointRegisterFile.getDoubleValue((int)operands[1]);
                               
                               double result = ft3 / ft2;
                               // 更新FCSR异常标志
                               FCSR.updateExceptions(ft3, ft2, result, "div");
                               FloatingPointRegisterFile.updateDoubleRegister((int)operands[0], result);
                           }
                       }));

       // 比较指令 - 单精度
       instructionList.add(
               new BasicInstruction("fcmp.clt.s $ft1,$ft2,$ft3",
                       "Single-precision floating-point compare less than",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000001101000 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               float ft2 = FloatingPointRegisterFile.getSingleValue((int)operands[2]);
                               float ft3 = FloatingPointRegisterFile.getSingleValue((int)operands[1]);
                               
                               int result = (ft3 < ft2) ? 1 : 0;
                               RegisterFile64.updateRegister((int)operands[0], result);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fcmp.cle.s $ft1,$ft2,$ft3",
                       "Single-precision floating-point compare less than or equal",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000001101001 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               float ft2 = FloatingPointRegisterFile.getSingleValue((int)operands[2]);
                               float ft3 = FloatingPointRegisterFile.getSingleValue((int)operands[1]);
                               
                               int result = (ft3 <= ft2) ? 1 : 0;
                               RegisterFile64.updateRegister((int)operands[0], result);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fcmp.cseq.s $ft1,$ft2,$ft3",
                       "Single-precision floating-point compare equal",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000001101010 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               float ft2 = FloatingPointRegisterFile.getSingleValue((int)operands[2]);
                               float ft3 = FloatingPointRegisterFile.getSingleValue((int)operands[1]);
                               
                               int result = (ft3 == ft2) ? 1 : 0;
                               RegisterFile64.updateRegister((int)operands[0], result);
                           }
                       }));

       // 比较指令 - 双精度
       instructionList.add(
               new BasicInstruction("fcmp.clt.d $ft1,$ft2,$ft3",
                       "Double-precision floating-point compare less than",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000001101100 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               double ft2 = FloatingPointRegisterFile.getDoubleValue((int)operands[2]);
                               double ft3 = FloatingPointRegisterFile.getDoubleValue((int)operands[1]);
                               
                               int result = (ft3 < ft2) ? 1 : 0;
                               RegisterFile64.updateRegister((int)operands[0], result);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fcmp.cle.d $ft1,$ft2,$ft3",
                       "Double-precision floating-point compare less than or equal",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000001101101 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               double ft2 = FloatingPointRegisterFile.getDoubleValue((int)operands[2]);
                               double ft3 = FloatingPointRegisterFile.getDoubleValue((int)operands[1]);
                               
                               int result = (ft3 <= ft2) ? 1 : 0;
                               RegisterFile64.updateRegister((int)operands[0], result);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fcmp.cseq.d $ft1,$ft2,$ft3",
                       "Double-precision floating-point compare equal",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000001101110 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               double ft2 = FloatingPointRegisterFile.getDoubleValue((int)operands[2]);
                               double ft3 = FloatingPointRegisterFile.getDoubleValue((int)operands[1]);
                               
                               int result = (ft3 == ft2) ? 1 : 0;
                               RegisterFile64.updateRegister((int)operands[0], result);
                           }
                       }));

       // 类型转换指令
       instructionList.add(
               new BasicInstruction("fcvt.d.s $ft1,$ft2",
                       "Convert single-precision to double-precision",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "00000000001110000 ccccc bbbbb",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               float ft2 = FloatingPointRegisterFile.getSingleValue((int)operands[1]);
                               
                               double result = ft2;
                               FloatingPointRegisterFile.updateDoubleRegister((int)operands[0], result);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fcvt.s.d $ft1,$ft2",
                       "Convert double-precision to single-precision",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "00000000001110001 ccccc bbbbb",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               double ft2 = FloatingPointRegisterFile.getDoubleValue((int)operands[1]);
                               
                               float result = (float) ft2;
                               FloatingPointRegisterFile.updateSingleRegister((int)operands[0], result);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fcvt.d.w $ft1,$t2",
                       "Convert word to double-precision",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "00000000001110010 ccccc bbbbb",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long t2 = RegisterFile64.getValue((int)operands[1]);
                               
                               double result = t2;
                               FloatingPointRegisterFile.updateDoubleRegister((int)operands[0], result);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fcvt.w.d $t1,$ft2",
                       "Convert double-precision to word",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "00000000001110011 ccccc bbbbb",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               double ft2 = FloatingPointRegisterFile.getDoubleValue((int)operands[1]);
                               
                               long result = Math.round(ft2);
                               RegisterFile64.updateRegister((int)operands[0], (int) result);
                           }
                       }));

       // 移动与加载指令
       instructionList.add(
               new BasicInstruction("fmov.s $ft1,$ft2",
                       "Move single-precision floating-point value",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "00000000001110100 ccccc bbbbb",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               float ft2 = FloatingPointRegisterFile.getSingleValue((int)operands[1]);
                               
                               FloatingPointRegisterFile.updateSingleRegister((int)operands[0], ft2);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fmov.d $ft1,$ft2",
                       "Move double-precision floating-point value",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "00000000001110101 ccccc bbbbb",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               double ft2 = FloatingPointRegisterFile.getDoubleValue((int)operands[1]);
                               
                               FloatingPointRegisterFile.updateDoubleRegister((int)operands[0], ft2);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fld.s $f1,$t2,-1000",
                       "Load word into Coprocessor 1 (FPU) : Set $f1 to 32-bit value from effective memory word address",
                       BasicInstructionFormat.TWO_R_I12_TYPE,
                       "0010101100 cccccccccccc bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               long[] operands = statement.getOperands();
                               try
                               {
                                   Coprocessor1.updateRegisterFloat ((int)operands[0],
                                           Memory.getInstance().getWord(
                                                   RegisterFile64.getValue ((int)operands[1]) + operands[2]));
                               }
                               catch (AddressErrorException e)
                               {
                                   throw new ProcessingException(statement, e);
                               }
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fld.d $f1,$t2,-1000",
                       "Load double word Coprocessor 1 (FPU)) : Set $f2 to 64-bit value from effective memory doubleword address",
                       BasicInstructionFormat.TWO_R_I12_TYPE,
                       "0010101110 cccccccccccc bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               long[] operands = statement.getOperands();
                               if (!Globals.memory.doublewordAligned(RegisterFile64.getValue ((int)operands[1]) + operands[2])) {
                                   throw new ProcessingException(statement,
                                           new AddressErrorException("address not aligned on doubleword boundary ",
                                                   Exceptions.ALIGN_EXCEPTION, RegisterFile64.getValue ((int)operands[1]) + operands[2]));
                               }
                               try//小端编址，高字节存放在低地址
                               {//高低位拼接
                                   Coprocessor1.updateRegisterDouble ((int)operands[0],
                                           Globals.memory.getWord(
                                                   RegisterFile64.getValue ((int)operands[1]) + operands[2])+
                                                   ((Globals.memory.getWord(
                                                           RegisterFile64.getValue ((int)operands[1]) + operands[2]+4))<<32));
                               }
                               catch (AddressErrorException e)
                               {
                                   throw new ProcessingException(statement, e);
                               }
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fst.s $f1,$t2,-1000",
                       "Store word from Coprocessor 1(FPU) to memory:Load low 32 bits in $f0 to memory",
                       BasicInstructionFormat.TWO_R_I12_TYPE,
                       "0010101101 cccccccccccc bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               try {
                                   long memoryAddress = RegisterFile64.getValue ((int)operands[1]) + operands[2];
                                   int data = Coprocessor1.get32bitValue ((int)operands[0]) & 0xFFFFFFFF;
                                   Globals.memory.setWord(memoryAddress, data);
                               } catch (AddressErrorException e) {
                                   throw new ProcessingException(statement, e);
                               }
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fst.d $f1,$t2,-1000",
                       "Store double word from Coprocessor 1(FPU) to memory: Store 64 bits in $f1 to memory",
                       BasicInstructionFormat.TWO_R_I12_TYPE,
                       "0010101111 cccccccccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               try {
                                   long memoryAddress = RegisterFile64.getValue ((int)operands[1]) + operands[2];
                                   long data = Coprocessor1.get64bitValue ((int)operands[0]);
                                   Globals.memory.setWord(memoryAddress, (int)(data));
                                   Globals.memory.setWord(memoryAddress+4,(int)(data>>32));
                               } catch (AddressErrorException e) {
                                   throw new ProcessingException(statement, e);
                               }
                           }
                       }));

       //////////// Branch ////////////////////////

      instructionList.add(
            new BasicInstruction("beq $t1,$t2,label",
                  "Branch if equal : Branch to statement at label's address if $t1 and $t2 are equal",
                  BasicInstructionFormat.TWO_R_I16_BRANCH_TYPE,
                  "010110 cccccccccccccccc  aaaaa bbbbb",
                  new SimulationCode() {
                     public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();

                               if (RegisterFile64.getValue((int)operands[0]) == RegisterFile64.getValue((int)operands[1])) {
                                  processBranch((int)operands[2]);
                               }
                           }
                  }));

      instructionList.add(
            new BasicInstruction("bne $t1,$t2,label",
                  "Branch if not equal : Branch to statement at label's address if $t1 and $t2 are not equal",
                  BasicInstructionFormat.TWO_R_I16_BRANCH_TYPE,
                  "010111 cccccccccccccccc   aaaaa bbbbb",
                  new SimulationCode() {
                     public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();

                               if (RegisterFile64.getValue((int)operands[0]) != RegisterFile64.getValue((int)operands[1])) {
                                  processBranch((int)operands[2]);
                               }
                           }
                  }));

      instructionList.add(
            new BasicInstruction("blt $t1,$t2,label",
                  "Branch if less to $t2 : Branch to statement at label's address if $t1 is less than $t2",
                  BasicInstructionFormat.TWO_R_I16_BRANCH_TYPE,
                  "011000 cccccccccccccccc aaaaa bbbbb ",
                  new SimulationCode() {
                     public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();

                               if (RegisterFile64.getValue((int)operands[0]) < RegisterFile64.getValue((int)operands[1])) {
                                  processBranch((int)operands[2]);
                               }
                           }
                  }));

      instructionList.add(
            new BasicInstruction("bge $t1,$t2,label",
                  "Branch if greater : Branch to statement at label's address if $t1 is greater than $t2",
                  BasicInstructionFormat.TWO_R_I16_BRANCH_TYPE,
                  "011001 cccccccccccccccc aaaaa bbbbb ",
                  new SimulationCode() {
                     public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();

                               if (RegisterFile64.getValue((int)operands[0]) >= RegisterFile64.getValue((int)operands[1])) {
                                  processBranch((int)operands[2]);
                               }
                           }
                  }));

      instructionList.add(
            new BasicInstruction("bltu $t1,$t2,label",
                  "Branch if less to unsigned $t2  : Branch to statement at label's address if $t1 is less than $t2",
                  BasicInstructionFormat.TWO_R_I16_BRANCH_TYPE,
                  "011010 cccccccccccccccc aaaaa bbbbb ",
                  new SimulationCode() {
                     public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();

                               if (Long.compareUnsigned(RegisterFile64.getValue((int)operands[0]), RegisterFile64.getValue((int)operands[1])) < 0) {
                                  processBranch((int)operands[2]);
                               }
                           }
                  }));

      instructionList.add(
            new BasicInstruction("bgeu $t1,$t2,label",
                  "Branch if greater  : Branch to statement at label's address if $t1 is greater than $t2",
                  BasicInstructionFormat.TWO_R_I16_BRANCH_TYPE,
                  "011011 cccccccccccccccc aaaaa bbbbb ",
                  new SimulationCode() {
                     public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();

                               if (Long.compareUnsigned(RegisterFile64.getValue((int)operands[0]), RegisterFile64.getValue((int)operands[1])) >= 0) {
                                  processBranch((int)operands[2]);
                               }
                           }
                  }));

      instructionList.add(
            new BasicInstruction("b label",
                  "Branch unconditionally   : Branch to statement at label's address",
                  BasicInstructionFormat.I26_TYPE,
                  "010100 aaaaa aaaaa aaaaa aaaaa aaaaaa",
                  new SimulationCode() {
                     public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               processBranch((int)operands[0]);
                           }
                  }));

      instructionList.add(
            new BasicInstruction("bl label",
                  "Branch unconditionally   : Branch to statement at label's address and save next instruction address to $ra",
                  BasicInstructionFormat.I26_TYPE,
                  "010101  aaaaa aaaaa   aaaaa aaaaaa aaaaa ",
                  new SimulationCode() {
                     public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               RegisterFile64.updateRegister(1, RegisterFile64.getProgramCounter());
                               processBranch((int)operands[0]);

                           }
                  }));

      instructionList.add(
            new BasicInstruction("jirl $t1,$t2,-1000",
                  "Jumps to the address of the immediate number plus register and link: Set $t1 to Program Counter (return address) then jump to statement at the address of the immediate number plus register ",
                  BasicInstructionFormat.JUMP_TYPE,
                  "010011 ccccc ccccc ccccc c bbbbb aaaaa ",
                  new SimulationCode() {
                     public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();

                               RegisterFile64.updateRegister((int)operands[0], RegisterFile64.getProgramCounter());
                               processJump((int)(RegisterFile64.getValue((int)operands[1]) + (operands[2] << 2)));

                           }
                  }));

       instructionList.add(
               new BasicInstruction("break 100",
                       "Break execution with code : Terminate program execution with specified exception code",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "000000 0000 1010100 aaaaa aaaaa aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {  // At this time I don't have exception processing or trap handlers
                               // so will just halt execution with a message.
                               long[] operands = statement.getOperands();
                               throw new ProcessingException(statement, "break instruction executed; code = "+  
                                       operands[0]+".", Exceptions.BREAKPOINT_EXCEPTION);
                           }
                       }));

       instructionList.add(
            new BasicInstruction("syscall $t1",
                  "Issue a system call: Execute the system call specified by value in $a0",
                  BasicInstructionFormat.THREE_R_TYPE,
                  "000000 0000 1010110   aaaaa  aaaaa aaaaa ",
                  new SimulationCode() {
                     public void simulate(ProgramStatement statement) throws ProcessingException {
                        // a7
                        if (Globals.debug) {
                           System.out.println("SYSCALL Begin");
                        }
                        findAndSimulateSyscall((int)RegisterFile64.getValue(11), statement);
                        if (Globals.debug) {
                           System.out.println("SYSCALL END");
                        }

                     }
                  }));
      /////// memory//////
      instructionList.add(
            new BasicInstruction("ld.b $t1,$t2,-1000",
                  "Load a Byte : set $t1 to the first byte of contents of effective memory word address",
                  BasicInstructionFormat.TWO_R_I12_TYPE,
                  " 0010100000   ccccc ccccc cc  bbbbb aaaaa ",
                  new SimulationCode() {
                     public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               try {
                                  // PRD v1.0 / FR-14：
                                  // ld.b 的有效地址是“字节地址”，允许非字对齐访问（如 base+7）。
                                  // 旧实现使用 getWord() 会在非 4 字节对齐地址抛出
                                  // "fetch address not aligned on word boundary"；
                                  // 这里改为 getByte() 再做符号扩展，保持 ld.b 语义正确。
                                  long address = RegisterFile64.getValue((int)operands[1]) + operands[2];
                                  int byteValue = Globals.memory.getByte(address);
                                  RegisterFile64.updateRegister((int)operands[0], (byte) byteValue);
                               } catch (AddressErrorException e) {
                                  throw new ProcessingException(statement, e);
                               }

                            }
                  }));

      instructionList.add(
            new BasicInstruction("ld.h $t1,$t2,-1000",
                  "Load a Byte : set $t1 to the first half word of contents of effective memory word address",
                  BasicInstructionFormat.TWO_R_I12_TYPE,
                  " 0010100001   ccccc ccccc cc  bbbbb aaaaa ",
                  new SimulationCode() {
                     public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               try {
                                  // PRD v1.1 / FR-15：
                                  // ld.h 的有效地址语义是“半字地址”，允许 2 字节对齐但非 4 字节对齐（如 base+2、base+6）。
                                  // 旧实现调用 getWord() 会把半字读取误判成字对齐异常；改为 getHalf() 后再做符号扩展。
                                  long address = RegisterFile64.getValue((int)operands[1]) + operands[2];
                                  int halfValue = Globals.memory.getHalf(address);
                                  RegisterFile64.updateRegister((int)operands[0], (short) halfValue);
                               } catch (AddressErrorException e) {
                                  throw new ProcessingException(statement, e);
                               }

                            }
                  }));

      instructionList.add(
            new BasicInstruction("ld.w $t1,$t2,-1000",
                  "Load a Byte : set $t1 to  contents of effective memory word address",
                  BasicInstructionFormat.TWO_R_I12_TYPE,
                  " 0010100010   ccccc ccccc cc  bbbbb aaaaa ",
                  new SimulationCode() {
                     public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               try {
                                  RegisterFile64.updateRegister((int)operands[0],
                                        (Globals.memory.getWord(
                                              RegisterFile64.getValue((int)operands[1]) + operands[2])));
                               } catch (AddressErrorException e) {
                                  throw new ProcessingException(statement, e);
                               }

                            }
                  }));

      instructionList.add(
            new BasicInstruction("ld.d $t1,$t2,-1000",
                  "Load a Double Word : set $t1 to 64-bit contents of effective memory address",
                  BasicInstructionFormat.TWO_R_I12_TYPE,
                  " 0010100011   ccccc ccccc cc  bbbbb aaaaa ",
                  new SimulationCode() {
                     public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               try {
                                  long address = RegisterFile64.getValue((int)operands[1]) + operands[2];
                                  long value = Globals.memory.getWord(address);
                                  value = value & 0xFFFFFFFFL;
                                  long value2 = Globals.memory.getWord(address + 4);
                                  value2 = value2 & 0xFFFFFFFFL;
                                  long result = (value2 << 32) | value;
                                  RegisterFile64.updateRegister((int)operands[0], result);
                               } catch (AddressErrorException e) {
                                  throw new ProcessingException(statement, e);
                               }

                            }
                  }));

      instructionList.add(
            new BasicInstruction("ld.bu $t1,$t2,-1000",
                  "Load a Byte : set $t1 to the zero-extended byte at effective memory byte address",
                  BasicInstructionFormat.TWO_R_I12_TYPE,
                  " 0010101000   ccccc ccccc cc  bbbbb aaaaa ",
                  new SimulationCode() {
                     public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               try {
                                  RegisterFile64.updateRegister((int)operands[0],
                                        Globals.memory.getByte(
                                              RegisterFile64.getValue((int)operands[1]) + operands[2]) & 0xffL);
                               } catch (AddressErrorException e) {
                                  throw new ProcessingException(statement, e);
                               }

                            }
                  }));

      instructionList.add(
            new BasicInstruction("ld.hu $t1,$t2,-1000",
                  "Load a Byte : set $t1 to the first half word of contents of effective memory word address",
                  BasicInstructionFormat.TWO_R_I12_TYPE,
                  " 0010101001   ccccc ccccc cc  bbbbb aaaaa ",
                  new SimulationCode() {
                     public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               try {
                                  // PRD v1.1 / FR-15：ld.hu 同样应按半字地址读取，允许半字对齐地址；
                                  // 结果为零扩展 16 位。
                                  long address = RegisterFile64.getValue((int)operands[1]) + operands[2];
                                  RegisterFile64.updateRegister((int)operands[0], Globals.memory.getHalf(address) & 0xffffL);
                               } catch (AddressErrorException e) {
                                  throw new ProcessingException(statement, e);
                               }

                            }
                  }));

      instructionList.add(
            new BasicInstruction("st.b $t1,$t2,-1000",
                  "Store byte : Store low 8 bits of $t1 into effective memory byte address",
                  BasicInstructionFormat.TWO_R_I12_TYPE,
                  " 0010100100   ccccc ccccc cc  bbbbb aaaaa ",
                  new SimulationCode() {
                     public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               try {
                                  Globals.memory.setByte(
                                        RegisterFile64.getValue((int)operands[1]) + operands[2],
                                          (int)(RegisterFile64.getValue((int)operands[0]) & 0xFF));
                               } catch (AddressErrorException e) {
                                  throw new ProcessingException(statement, e);
                               }

                            }
                  }));

      instructionList.add(
            new BasicInstruction("st.h $t1,$t2,-1000",
                  "Store halfword : Store low 16 bits of $t1 into effective memory halfword address",
                  BasicInstructionFormat.TWO_R_I12_TYPE,
                  " 0010100101   ccccc ccccc cc  bbbbb aaaaa ",
                  new SimulationCode() {
                     public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               try {
                                  // 半字存储应走 setHalf：仅要求 2 字节对齐。
                                  // 旧实现误用 setWord(...,2) 会套用“字对齐(4 字节)”检查，
                                  // 在诸如 base+2 的合法半字地址上抛出
                                  // "store address not aligned on word boundary"。
                                  Globals.memory.setHalf(
                                        RegisterFile64.getValue((int)operands[1]) + operands[2],
                                          (int)RegisterFile64.getValue((int)operands[0]));
                               } catch (AddressErrorException e) {
                                  throw new ProcessingException(statement, e);
                               }

                            }
                  }));

      instructionList.add(
            new BasicInstruction("st.w $t1,$t2,-1000",
                  "Store word : Store contents of $t1 into effective memory word address",
                  BasicInstructionFormat.TWO_R_I12_TYPE,
                  " 0010100110   ccccc ccccc cc  bbbbb aaaaa ",
                  new SimulationCode() {
                     public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               try {
                                  Globals.memory.setWord(
                                        RegisterFile64.getValue((int)operands[1]) + operands[2],
                                          (int)RegisterFile64.getValue((int)operands[0]),4);
                               } catch (AddressErrorException e) {
                                  throw new ProcessingException(statement, e);
                               }

                            }
                  }));

      instructionList.add(
            new BasicInstruction("st.d $t1,$t2,-1000",
                  "Store double word : Store 64-bit contents of $t1 into effective memory address",
                  BasicInstructionFormat.TWO_R_I12_TYPE,
                  " 0010100111   ccccc ccccc cc  bbbbb aaaaa ",
                  new SimulationCode() {
                     public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               try {
                                  long address = RegisterFile64.getValue((int)operands[1]) + operands[2];
                                  long value = RegisterFile64.getValue((int)operands[0]);
                                  int lowWord = (int)(value & 0xFFFFFFFFL);
                                  int highWord = (int)((value >> 32) & 0xFFFFFFFFL);
                                  Globals.memory.setWord(address, lowWord, 4);
                                  Globals.memory.setWord(address + 4, highWord, 4);
                               } catch (AddressErrorException e) {
                                  throw new ProcessingException(statement, e);
                               }

                            }
                  }));

      instructionList.add(
            new BasicInstruction("rdcntvh.w $t1",
                  " Read Timer value : Set $t1 the higher 32 bit to StableCounter",
                  BasicInstructionFormat.THREE_R_TYPE,
                  "000000000000000001100100000aaaaa",
                  new SimulationCode() {
                     public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               RegisterFile64.updateRegister((int)operands[0], RegisterFile.getStableCounterHighRegister().getValue());

                            }
                  }));
      instructionList.add(
            new BasicInstruction("rdcntvl.w $t1",
                  " Read Timer value : Set $t1 to the lower 32 bits of StableCounter",
                  BasicInstructionFormat.THREE_R_TYPE,
                  "000000000000000001100000000aaaaa",
                  new SimulationCode() {
                     public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               RegisterFile64.updateRegister((int)operands[0], RegisterFile.getStableCounterLowRegister().getValue());

                            }
                  }));

      instructionList.add(
            new BasicInstruction("rdcntvh.d $t1",
                  " Read Timer value : Set $t1 to the higher 64 bits of StableCounter",
                  BasicInstructionFormat.THREE_R_TYPE,
                  "000000000000000001100100001aaaaa",
                  new SimulationCode() {
                     public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               RegisterFile64.updateRegister((int)operands[0], RegisterFile.getStableCounterHighRegister().getValue());

                            }
                  }));

      instructionList.add(
            new BasicInstruction("rdcntvl.d $t1",
                  " Read Timer value : Set $t1 to the lower 64 bits of StableCounter",
                  BasicInstructionFormat.THREE_R_TYPE,
                  "000000000000000001100000001aaaaa",
                  new SimulationCode() {
                     public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               RegisterFile64.updateRegister((int)operands[0], RegisterFile.getStableCounterLowRegister().getValue());

                            }
                  }));

       /////////////////////// Floating Point Instructions Start Here ///////////////////////////


       //---------------------------------------F{ADD/SUB/MUL/DIV}.{S/D}----------------------------------------------//
       instructionList.add(
               new BasicInstruction("fadd.s $f0,$f1,$f3",
                       "Floating point addition single precision : Set $f0 to single-precision floating point value of $f1 plus $f3",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000001000000001 ccccc bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               //operands
                               long[] operands = statement.getOperands();
                               //exception
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue((int)operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue((int)operands[2]);
                               float src1=Float.intBitsToFloat(src1Raw);
                               float src2=Float.intBitsToFloat(src2Raw);
                               Quadruple operator1=new Quadruple(src1);
                               Quadruple operator2=new Quadruple(src2);

                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)||FloatingException.isSNaN(src2Raw)
                                       ||(src1==Float.NEGATIVE_INFINITY&&src2==Float.POSITIVE_INFINITY)
                                       ||(src2==Float.NEGATIVE_INFINITY&&src1==Float.POSITIVE_INFINITY)){

                                    exception.add(FloatingException.INVALID_OPERATION);
                               }

                               //进行运算
                               operator2.add(operator1);
                               //运算后舍入
                               float result=FloatingException.getRoundOffResultFloat(operator2);
                               //获取异常
                               //第一个参数是 舍入结果 result
                               //第二个参数是 未舍入的中间结果 operator2
                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator2,true));
                               //送入异常判断
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }

                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               int nan=FloatingException.getPriorityNan(src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble((int)operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterFloat((int)operands[0], Float.floatToIntBits(result));
                               }
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fadd.d $f0,$f1,$f3",
                       "Floating point addition double precision : Set $f0 to double-precision floating point value of $f1 plus $f3",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000001000000010 ccccc bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               //operands
                               long[] operands = statement.getOperands();
                               //exception
                               ArrayList<Integer> exception = new ArrayList<>();
                               long src1Raw=Coprocessor1.get64bitValue((int)operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue((int)operands[2]);
                               double src1=Double.longBitsToDouble(src1Raw);
                               double src2=Double.longBitsToDouble(src2Raw);
                               Quadruple operator1=new Quadruple(src1);
                               Quadruple operator2=new Quadruple(src2);

                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)||FloatingException.isSNaN(src2Raw)
                                       ||(src1==Double.NEGATIVE_INFINITY&&src2==Double.POSITIVE_INFINITY)
                                       ||(src2==Double.NEGATIVE_INFINITY&&src1==Double.POSITIVE_INFINITY)){

                                   exception.add(FloatingException.INVALID_OPERATION);
                               }

                               //进行运算
                               operator2.add(operator1);
                               //运算后舍入
                               double result=FloatingException.getRoundOffResultDouble(operator2);
                               //获取异常
                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator2,false));
                               //送入异常判断
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }

                               //判断是否存在NaN
                               long nan=FloatingException.getPriorityNan(src1Raw,src2Raw);
                               if(nan!=0){
                                   result=nan;
                               }

                               Coprocessor1.updateRegisterDouble((int)operands[0],Double.doubleToLongBits(result));
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fsub.s $f0,$f1,$f3",
                       "Floating point subtraction single precision : Set $f0 to single-precision floating point value of $f1 subtract $f3",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000001000000101 ccccc bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               //operands
                               long[] operands = statement.getOperands();
                               //exception
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue((int)operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue((int)operands[2]);
                               float src1=Float.intBitsToFloat(src1Raw);
                               float src2=Float.intBitsToFloat(src2Raw);
                               Quadruple operator1=new Quadruple(src1);
                               Quadruple operator2=new Quadruple(src2);

                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)||FloatingException.isSNaN(src2Raw)
                                       ||(src1==Float.POSITIVE_INFINITY&&src2==Float.POSITIVE_INFINITY)
                                       ||(src2==Float.NEGATIVE_INFINITY&&src1==Float.NEGATIVE_INFINITY)) {

                                   exception.add(FloatingException.INVALID_OPERATION);
                               }

                               //进行运算
                               operator1.subtract(operator2);
                               //运算后舍入
                               float result=FloatingException.getRoundOffResultFloat(operator1);
                               //获取异常
                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator1,true));
                               //送入异常判断
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }

                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               int nan=FloatingException.getPriorityNan(src1Raw,src2Raw);
                               if(nan!=0){
                                   result=nan;
                               }

                               Coprocessor1.updateRegisterFloat((int)operands[0], Float.floatToIntBits(result));
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fsub.d $f0,$f1,$f3",
                       "Floating point subtraction double precision : Set $f0 to double-precision floating point value of $f1 subtract $f3",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000001000000110 ccccc bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               //operands
                               long[] operands = statement.getOperands();
                               //exception
                               ArrayList<Integer> exception = new ArrayList<>();
                               long src1Raw=Coprocessor1.get64bitValue((int)operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue((int)operands[2]);
                               double src1=Double.longBitsToDouble(src1Raw);
                               double src2=Double.longBitsToDouble(src2Raw);
                               Quadruple operator1=new Quadruple(src1);
                               Quadruple operator2=new Quadruple(src2);

                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)||FloatingException.isSNaN(src2Raw)
                                       ||(src1==Double.POSITIVE_INFINITY&&src2==Double.POSITIVE_INFINITY)
                                       ||(src2==Double.NEGATIVE_INFINITY&&src1==Double.NEGATIVE_INFINITY)){

                                   exception.add(FloatingException.INVALID_OPERATION);
                               }

                               //进行运算
                               operator1.subtract(operator2);
                               //运算后舍入
                               double result=FloatingException.getRoundOffResultDouble(operator1);
                               //获取异常
                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator1,false));
                               //送入异常判断
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }

                               //判断是否存在NaN
                               long nan=FloatingException.getPriorityNan(src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble((int)operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterDouble((int)operands[0], Double.doubleToLongBits(result));
                               }
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fmul.s $f0,$f1,$f3",
                       "Floating point multiplication single precision : Set $f0 to single-precision floating point value of $f1 multiply $f3",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000001000001001 ccccc bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               //operands
                               long[] operands = statement.getOperands();
                               //exception
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue((int)operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue((int)operands[2]);
                               float src1=Float.intBitsToFloat(src1Raw);
                               float src2=Float.intBitsToFloat(src2Raw);
                               Quadruple operator1=new Quadruple(src1);
                               Quadruple operator2=new Quadruple(src2);

                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)||FloatingException.isSNaN(src2Raw)
                                       ||(src1==0&&Float.isInfinite(src2))
                                       ||(src2==0&&Float.isInfinite(src1))){
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }

                               //进行运算
                               operator2.multiply(operator1);
                               //运算后舍入
                               float result=FloatingException.getRoundOffResultFloat(operator2);
                               //获取异常
                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator2,true));
                               //送入异常判断
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }

                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               int nan=FloatingException.getPriorityNan(src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble((int)operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterFloat((int)operands[0], Float.floatToIntBits(result));
                               }
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fmul.d $f0,$f1,$f3",
                       "Floating point multiplication double precision : Set $f0 to double-precision floating point value of $f1 multiply $f3",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000001000001010 ccccc bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               //operands
                               long[] operands = statement.getOperands();
                               //exception
                               ArrayList<Integer> exception = new ArrayList<>();
                               long src1Raw=Coprocessor1.get64bitValue((int)operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue((int)operands[2]);
                               double src1=Double.longBitsToDouble(src1Raw);
                               double src2=Double.longBitsToDouble(src2Raw);
                               Quadruple operator1=new Quadruple(src1);
                               Quadruple operator2=new Quadruple(src2);

                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)||FloatingException.isSNaN(src2Raw)
                                       ||(src1==0&&Double.isInfinite(src2))
                                       ||(src2==0&&Double.isInfinite(src1))){
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }

                               //进行运算
                               operator2.multiply(operator1);
                               //运算后舍入
                               double result=FloatingException.getRoundOffResultDouble(operator2);
                               //获取异常
                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator2,false));
                               //送入异常判断
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }

                               //判断是否存在NaN
                               long nan=FloatingException.getPriorityNan(src1Raw,src2Raw);
                               if(nan!=0){
                                   result=nan;
                               }
                               Coprocessor1.updateRegisterDouble((int)operands[0],Double.doubleToLongBits(result));
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fdiv.s $f0,$f1,$f3",
                       "Floating point division single precision : Set $f0 to single-precision floating point value of $f1 divide $f3",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000001000001101 ccccc bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               //operands
                               long[] operands = statement.getOperands();
                               //exception
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue((int)operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue((int)operands[2]);
                               float src1=Float.intBitsToFloat(src1Raw);
                               float src2=Float.intBitsToFloat(src2Raw);
                               Quadruple operator1=new Quadruple(src1);
                               Quadruple operator2=new Quadruple(src2);

                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)||FloatingException.isSNaN(src2Raw)
                                       ||(Float.isInfinite(src1)&&Float.isInfinite(src2))
                                       ||(src1==0&&src2==0)) {

                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //被0除
                               if(operator2.isZero()){
                                   exception.add(FloatingException.DIVISION_BY_ZERO);
                               }

                               //进行运算
                               operator1.divide(operator2);
                               //运算后舍入
                               float result=FloatingException.getRoundOffResultFloat(operator1);
                               //获取异常
                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator1,true));
                               //送入异常判断
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }

                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               int nan=FloatingException.getPriorityNan(src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble((int)operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterFloat((int)operands[0], Float.floatToIntBits(result));
                               }
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fdiv.d $f0,$f1,$f3",
                       "Floating point division double precision : Set $f0 to double-precision floating point value of $f1 divide $f3",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000001000001110 ccccc bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               //operands
                               long[] operands = statement.getOperands();
                               //exception
                               ArrayList<Integer> exception = new ArrayList<>();
                               long src1Raw=Coprocessor1.get64bitValue((int)operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue((int)operands[2]);
                               double src1=Double.longBitsToDouble(src1Raw);
                               double src2=Double.longBitsToDouble(src2Raw);
                               Quadruple operator1=new Quadruple(src1);
                               Quadruple operator2=new Quadruple(src2);

                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)||FloatingException.isSNaN(src2Raw)
                                       ||(Double.isInfinite(src1)&&Double.isInfinite(src2))
                                       ||(src1==0&&src2==0)) {

                                   exception.add(FloatingException.INVALID_OPERATION);
                               }

                               if(operator2.isZero()){
                                   exception.add(FloatingException.DIVISION_BY_ZERO);
                               }
                               //进行运算
                               operator1.divide(operator2);
                               //运算后舍入
                               double result=FloatingException.getRoundOffResultDouble(operator1);
                               //获取异常
                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator1,false));
                               //送入异常判断
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }

                               //判断是否存在NaN
                               long nan=FloatingException.getPriorityNan(src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble((int)operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterDouble((int)operands[0], Double.doubleToLongBits(result));
                               }
                           }
                       }));


       //---------------------------------------F{MADD/MSUB/NMADD/NMSUB}.{S/D}----------------------------------------------//

       //f0 = f1*f2 + f3
       instructionList.add(
               new BasicInstruction("fmadd.s $f0,$f1,$f2,$f3",
                       "Floating point operation multiply and add single precision: Set $f0 to the single-precision floating point value obtained by multiplying $f1 by $f2 and adding $f3",
                       BasicInstructionFormat.FOUR_R_TYPE,
                       "000010000001 ddddd ccccc bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               //创建异常数组
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue((int)operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue((int)operands[2]);
                               int src3Raw=Coprocessor1.get32bitValue((int)operands[3]);
                               float src1=Float.intBitsToFloat(src1Raw);
                               float src2=Float.intBitsToFloat(src2Raw);
                               float src3=Float.intBitsToFloat(src3Raw);
                               Quadruple operator1=new Quadruple(src1);
                               Quadruple operator2=new Quadruple(src2);
                               Quadruple operator3=new Quadruple(src3);
                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)
                                       ||FloatingException.isSNaN(src2Raw)
                                       ||FloatingException.isSNaN(src3Raw) //对SNan的操作
                                       ||(Float.isInfinite(src1)&&src2==0) //0和无穷做乘法
                                       ||(Float.isInfinite(src2)&&src1==0)
                                       ||(src2*src1==Float.POSITIVE_INFINITY&&src3==Float.NEGATIVE_INFINITY)
                                       ||(src2*src1==Float.NEGATIVE_INFINITY&&src3==Float.POSITIVE_INFINITY)){//正负无穷做加法
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //进行运算
                               operator2.multiply(operator1);
                               operator2.add(operator3);
                               //运算后舍入
                               float result=FloatingException.getRoundOffResultFloat(operator2);
                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator2,true));
                               //送入异常判断
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }

                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               int nan=FloatingException.getPriorityNan(src3Raw,src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble((int)operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterFloat((int)operands[0], Float.floatToIntBits(result));
                               }

                               Coprocessor1.updateRegisterFloat((int)operands[0], Float.floatToIntBits(result));
                           }
                       }));

       //f0 = f1*f2 - f3
       instructionList.add(
               new BasicInstruction("fmadd.d $f0,$f1,$f2,$f3",
                       "Floating point operation multiply and add double precision: Set $f0 to the double-precision floating point value obtained by multiplying $f1 by $f2 and adding $f3",
                       BasicInstructionFormat.FOUR_R_TYPE,
                       "000010000010 ddddd ccccc bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               //创建异常数组
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               long src1Raw=Coprocessor1.get64bitValue((int)operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue((int)operands[2]);
                               long src3Raw=Coprocessor1.get64bitValue((int)operands[3]);
                               double src1=Double.longBitsToDouble(src1Raw);
                               double src2=Double.longBitsToDouble(src2Raw);
                               double src3=Double.longBitsToDouble(src3Raw);
                               Quadruple operator1=new Quadruple(src1);
                               Quadruple operator2=new Quadruple(src2);
                               Quadruple operator3=new Quadruple(src3);
                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)
                                       ||FloatingException.isSNaN(src2Raw)
                                       ||FloatingException.isSNaN(src3Raw) //对SNan的操作
                                       ||(Double.isInfinite(src1)&&src2==0) //0和无穷做乘法
                                       ||(Double.isInfinite(src2)&&src1==0)
                                       ||(src2*src1==Double.POSITIVE_INFINITY&&src3==Double.NEGATIVE_INFINITY)
                                       ||(src2*src1==Double.NEGATIVE_INFINITY&&src3==Double.POSITIVE_INFINITY)){//正负无穷做加法
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //进行运算
                               operator2.multiply(operator1);
                               operator2.add(operator3);
                               //运算后舍入
                               double result=FloatingException.getRoundOffResultDouble(operator2);
                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator2,false));
                               //送入异常判断
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }

                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               long nan=FloatingException.getPriorityNan(src3Raw,src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble((int)operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterDouble((int)operands[0], Double.doubleToLongBits(result));
                               }
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fmsub.s $f0,$f1,$f2,$f3",
                       "Floating point operation multiply and subtract single precision: Set $f0 to the single-precision floating point value obtained by multiplying $f1 by $f2 and subtracting $f3",
                       BasicInstructionFormat.FOUR_R_TYPE,
                       "000010000101 ddddd ccccc bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               //创建异常数组
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue((int)operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue((int)operands[2]);
                               int src3Raw=Coprocessor1.get32bitValue((int)operands[3]);
                               float src1=Float.intBitsToFloat(src1Raw);
                               float src2=Float.intBitsToFloat(src2Raw);
                               float src3=Float.intBitsToFloat(src3Raw);
                               Quadruple operator1=new Quadruple(src1);
                               Quadruple operator2=new Quadruple(src2);
                               Quadruple operator3=new Quadruple(src3);
                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)
                                       ||FloatingException.isSNaN(src2Raw)
                                       ||FloatingException.isSNaN(src3Raw) //对SNan的操作
                                       ||(Float.isInfinite(src1)&&src2==0) //0和无穷做乘法
                                       ||(Float.isInfinite(src2)&&src1==0)
                                       ||(src2*src1==Float.POSITIVE_INFINITY&&src3==Float.POSITIVE_INFINITY)
                                       ||(src2*src1==Float.NEGATIVE_INFINITY&&src3==Float.NEGATIVE_INFINITY)){//正负无穷做加法
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //进行运算
                               operator2.multiply(operator1);
                               operator2.subtract(operator3);
                               //运算后舍入
                               float result=FloatingException.getRoundOffResultFloat(operator2);
                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator2,true));
                               //送入异常判断
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }

                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               int nan=FloatingException.getPriorityNan(src3Raw,src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble((int)operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterFloat((int)operands[0], Float.floatToIntBits(result));
                               }
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fmsub.d $f0,$f1,$f2,$f3",
                       "Floating point operation multiply and subtract double precision: Set $f0 to the double-precision floating point value obtained by multiplying $f1 by $f2 and subtracting $f3",
                       BasicInstructionFormat.FOUR_R_TYPE,
                       "000010000110 ddddd ccccc bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               //创建异常数组
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               long src1Raw=Coprocessor1.get64bitValue((int)operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue((int)operands[2]);
                               long src3Raw=Coprocessor1.get64bitValue((int)operands[3]);
                               double src1=Double.longBitsToDouble(src1Raw);
                               double src2=Double.longBitsToDouble(src2Raw);
                               double src3=Double.longBitsToDouble(src3Raw);
                               Quadruple operator1=new Quadruple(src1);
                               Quadruple operator2=new Quadruple(src2);
                               Quadruple operator3=new Quadruple(src3);
                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)
                                       ||FloatingException.isSNaN(src2Raw)
                                       ||FloatingException.isSNaN(src3Raw) //对SNan的操作
                                       ||(Double.isInfinite(src1)&&src2==0) //0和无穷做乘法
                                       ||(Double.isInfinite(src2)&&src1==0)
                                       ||(src2*src1==Double.POSITIVE_INFINITY&&src3==Double.POSITIVE_INFINITY)
                                       ||(src2*src1==Double.NEGATIVE_INFINITY&&src3==Double.NEGATIVE_INFINITY)){//正负无穷做加法
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //进行运算
                               operator2.multiply(operator1);
                               operator2.subtract(operator3);
                               //运算后舍入
                               double result=FloatingException.getRoundOffResultDouble(operator2);
                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator2,false));
                               //送入异常判断
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }

                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               long nan=FloatingException.getPriorityNan(src3Raw,src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble((int)operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterDouble((int)operands[0], Double.doubleToLongBits(result));
                               }
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fnmadd.s $f0,$f1,$f2,$f3",
                       "Floating point operation negative multiply and add single precision: Set $f0 to the single-precision floating point value obtained by multiplying the negation of $f1 by $f2 and adding $f3",
                       BasicInstructionFormat.FOUR_R_TYPE,
                       "000010001001 ddddd ccccc bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               //创建异常数组
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue((int)operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue((int)operands[2]);
                               int src3Raw=Coprocessor1.get32bitValue((int)operands[3]);
                               float src1=Float.intBitsToFloat(src1Raw);
                               float src2=Float.intBitsToFloat(src2Raw);
                               float src3=Float.intBitsToFloat(src3Raw);
                               Quadruple operator1=new Quadruple(src1);
                               Quadruple operator2=new Quadruple(src2);
                               Quadruple operator3=new Quadruple(src3);
                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)
                                       ||FloatingException.isSNaN(src2Raw)
                                       ||FloatingException.isSNaN(src3Raw) //对SNan的操作
                                       ||(Float.isInfinite(src1)&&src2==0) //0和无穷做乘法
                                       ||(Float.isInfinite(src2)&&src1==0)
                                       ||(src2*src1==Float.POSITIVE_INFINITY&&src3==Float.NEGATIVE_INFINITY)
                                       ||(src2*src1==Float.NEGATIVE_INFINITY&&src3==Float.POSITIVE_INFINITY)){//正负无穷做加法
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //进行运算
                               operator2.multiply(operator1);
                               operator2.add(operator3);
                               operator2.negate();
                               //运算后舍入
                               float result=FloatingException.getRoundOffResultFloat(operator2);
                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator2,true));
                               //送入异常判断
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }

                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               int nan=FloatingException.getPriorityNan(src3Raw,src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble((int)operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterFloat((int)operands[0], Float.floatToIntBits(result));
                               }
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fnmadd.d $f0,$f1,$f2,$f3",
                       "Floating point operation negative multiply and add double precision: Set $f0 to the double-precision floating point value obtained by adding the result of multiplying $f1 by $f2 from $f3",
                       BasicInstructionFormat.FOUR_R_TYPE,
                       "000010001010 ddddd ccccc bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               //创建异常数组
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               long src1Raw=Coprocessor1.get64bitValue((int)operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue((int)operands[2]);
                               long src3Raw=Coprocessor1.get64bitValue((int)operands[3]);
                               double src1=Double.longBitsToDouble(src1Raw);
                               double src2=Double.longBitsToDouble(src2Raw);
                               double src3=Double.longBitsToDouble(src3Raw);
                               Quadruple operator1=new Quadruple(src1);
                               Quadruple operator2=new Quadruple(src2);
                               Quadruple operator3=new Quadruple(src3);
                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)
                                       ||FloatingException.isSNaN(src2Raw)
                                       ||FloatingException.isSNaN(src3Raw) //对SNan的操作
                                       ||(Double.isInfinite(src1)&&src2==0) //0和无穷做乘法
                                       ||(Double.isInfinite(src2)&&src1==0)
                                       ||(src2*src1==Double.POSITIVE_INFINITY&&src3==Double.NEGATIVE_INFINITY)
                                       ||(src2*src1==Double.NEGATIVE_INFINITY&&src3==Double.POSITIVE_INFINITY)){//正负无穷做加法
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //进行运算
                               operator2.multiply(operator1);
                               operator2.add(operator3);
                               operator2.negate();
                               //运算后舍入
                               double result=FloatingException.getRoundOffResultDouble(operator2);
                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator2,false));
                               //送入异常判断
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }

                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               long nan=FloatingException.getPriorityNan(src3Raw,src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble((int)operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterDouble((int)operands[0], Double.doubleToLongBits(result));
                               }
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fnmsub.s $f0,$f1,$f2,$f3",
                       "Floating point operation negative multiply and subtract single precision: Set $f0 to the single-precision floating point value obtained by subtracting the result of multiplying $f1 by $f2 from $f3",
                       BasicInstructionFormat.FOUR_R_TYPE,
                       "000010001101 ddddd ccccc bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               //创建异常数组
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue((int)operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue((int)operands[2]);
                               int src3Raw=Coprocessor1.get32bitValue((int)operands[3]);
                               float src1=Float.intBitsToFloat(src1Raw);
                               float src2=Float.intBitsToFloat(src2Raw);
                               float src3=Float.intBitsToFloat(src3Raw);
                               Quadruple operator1=new Quadruple(src1);
                               Quadruple operator2=new Quadruple(src2);
                               Quadruple operator3=new Quadruple(src3);
                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)
                                       ||FloatingException.isSNaN(src2Raw)
                                       ||FloatingException.isSNaN(src3Raw) //对SNan的操作
                                       ||(Float.isInfinite(src1)&&src2==0) //0和无穷做乘法
                                       ||(Float.isInfinite(src2)&&src1==0)
                                       ||(src2*src1==Float.POSITIVE_INFINITY&&src3==Float.POSITIVE_INFINITY)
                                       ||(src2*src1==Float.NEGATIVE_INFINITY&&src3==Float.NEGATIVE_INFINITY)){//正负无穷做加法
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //进行运算
                               operator2.multiply(operator1);
                               operator2.subtract(operator3);
                               operator2.negate();
                               //运算后舍入
                               float result=FloatingException.getRoundOffResultFloat(operator2);
                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator2,true));
                               //送入异常判断
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }

                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               int nan=FloatingException.getPriorityNan(src3Raw,src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble((int)operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterFloat((int)operands[0], Float.floatToIntBits(result));
                               }
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fnmsub.d $f0,$f1,$f2,$f3",
                       "Floating point operation negative multiply and subtract double precision: Set $f0 to the double-precision floating point value obtained by subtracting the result of multiplying $f1 by $f2 from $f3",
                       BasicInstructionFormat.FOUR_R_TYPE,
                       "000010001110 ddddd ccccc bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               //创建异常数组
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               long src1Raw=Coprocessor1.get64bitValue((int)operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue((int)operands[2]);
                               long src3Raw=Coprocessor1.get64bitValue((int)operands[3]);
                               double src1=Double.longBitsToDouble(src1Raw);
                               double src2=Double.longBitsToDouble(src2Raw);
                               double src3=Double.longBitsToDouble(src3Raw);
                               Quadruple operator1=new Quadruple(src1);
                               Quadruple operator2=new Quadruple(src2);
                               Quadruple operator3=new Quadruple(src3);
                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)
                                       ||FloatingException.isSNaN(src2Raw)
                                       ||FloatingException.isSNaN(src3Raw) //对SNan的操作
                                       ||(Double.isInfinite(src1)&&src2==0) //0和无穷做乘法
                                       ||(Double.isInfinite(src2)&&src1==0)
                                       ||(src2*src1==Double.POSITIVE_INFINITY&&src3==Double.POSITIVE_INFINITY)
                                       ||(src2*src1==Double.NEGATIVE_INFINITY&&src3==Double.NEGATIVE_INFINITY)){//正负无穷做加法
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //进行运算
                               operator2.multiply(operator1);
                               operator2.subtract(operator3);
                               operator2.negate();
                               //运算后舍入
                               double result=FloatingException.getRoundOffResultDouble(operator2);
                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator2,false));
                               //送入异常判断
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }

                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               long nan=FloatingException.getPriorityNan(src3Raw,src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble((int)operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterDouble((int)operands[0], Double.doubleToLongBits(result));
                               }
                           }
                       }));


       //---------------------------------------F{MAX/MIN}.{S/D}----------------------------------------------//
       instructionList.add(
               new BasicInstruction("fmax.s $f0,$f1,$f2",
                       "Floating point maximum single precision : Set $f0 to single-precision floating point value of maximum value between $f1 and $f2",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000001000010001 ccccc bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               //创建异常数组
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue((int)operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue((int)operands[2]);
                               float src1=Float.intBitsToFloat(src1Raw);
                               float src2=Float.intBitsToFloat(src2Raw);
                               Quadruple operator1=new Quadruple(src1);
                               Quadruple operator2=new Quadruple(src2);
                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)
                                       ||FloatingException.isSNaN(src2Raw)){
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //进行运算
                               operator2.assignMax(operator1);
                               //运算后舍入
                               float result=FloatingException.getRoundOffResultFloat(operator2);
                               //获取例外列表
                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator2,true));
                               //送入异常判断
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               int nan=FloatingException.getPriorityNan(src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble((int)operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterDouble((int)operands[0], Double.doubleToLongBits(result));
                               }
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fmax.d $f0,$f1,$f2",
                       "Floating point maximum double precision : Set $f0 to double-precision floating point value of maximum value between $f1 and $f2",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000001000010010 ccccc bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               //创建异常数组
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               long src1Raw=Coprocessor1.get64bitValue((int)operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue((int)operands[2]);
                               double src1=Double.longBitsToDouble(src1Raw);
                               double src2=Double.longBitsToDouble(src2Raw);
                               Quadruple operator1=new Quadruple(src1);
                               Quadruple operator2=new Quadruple(src2);
                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)
                                       ||FloatingException.isSNaN(src2Raw)){
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //进行运算
                               operator2.assignMax(operator1);
                               //运算后舍入
                               double result=FloatingException.getRoundOffResultDouble(operator2);
                               //获取例外列表
                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator2,false));
                               //送入异常判断
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               long nan=FloatingException.getPriorityNan(src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble((int)operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterDouble((int)operands[0], Double.doubleToLongBits(result));
                               }
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fmin.s $f0,$f1,$f2",
                       "Floating point minimum single precision : Set $f0 to single-precision floating point value of minimum value between $f1 and $f2",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000001000010101 ccccc bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               //创建异常数组
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue((int)operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue((int)operands[2]);
                               float src1=Float.intBitsToFloat(src1Raw);
                               float src2=Float.intBitsToFloat(src2Raw);
                               Quadruple operator1=new Quadruple(src1);
                               Quadruple operator2=new Quadruple(src2);
                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)
                                       ||FloatingException.isSNaN(src2Raw)){
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //进行运算
                               operator2.assignMin(operator1);
                               //运算后舍入
                               float result=FloatingException.getRoundOffResultFloat(operator2);
                               //获取例外列表
                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator2,true));
                               //送入异常判断
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               int nan=FloatingException.getPriorityNan(src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble((int)operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterDouble((int)operands[0], Double.doubleToLongBits(result));
                               }
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fmin.d $f0,$f1,$f2",
                       "Floating point minimum double precision : Set $f0 to double-precision floating point value of minimum value between $f1 and $f2",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000001000010110 ccccc bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               //创建异常数组
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               long src1Raw=Coprocessor1.get64bitValue((int)operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue((int)operands[2]);
                               double src1=Double.longBitsToDouble(src1Raw);
                               double src2=Double.longBitsToDouble(src2Raw);
                               Quadruple operator1=new Quadruple(src1);
                               Quadruple operator2=new Quadruple(src2);
                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)
                                       ||FloatingException.isSNaN(src2Raw)){
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //进行运算
                               operator2.assignMin(operator1);
                               //运算后舍入
                               double result=FloatingException.getRoundOffResultDouble(operator2);
                               //获取例外列表
                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator2,false));
                               //送入异常判断
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               long nan=FloatingException.getPriorityNan(src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble((int)operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterDouble((int)operands[0], Double.doubleToLongBits(result));                               }
                           }
                       }));


       //---------------------------------------F{MAXA/MINA}.{S/D}----------------------------------------------//
       instructionList.add(
               new BasicInstruction("fmaxa.s $f0,$f1,$f2",
                       "Floating point absolute value maximum single precision : Set $f0 to single-precision floating point value of maximum value between absolute $f1 and absolute $f2",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000001000011001 ccccc bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               //创建异常数组
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue((int)operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue((int)operands[2]);
                               float src1=Float.intBitsToFloat(src1Raw);
                               float src2=Float.intBitsToFloat(src2Raw);
                               Quadruple operator1=new Quadruple(src1);
                               Quadruple operator2=new Quadruple(src2);
                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)
                                       ||FloatingException.isSNaN(src2Raw)){
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //进行运算
                               Quadruple operator3=new Quadruple(operator2.abs().assignMax(operator1.abs()));
                               //运算后舍入
                               float result;
                               if(operator3.equals(operator2.abs())){
                                   result=FloatingException.getRoundOffResultFloat(new Quadruple(src2));
                                   operator2=new Quadruple(src2);
                                   exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator2,true));
                               }
                               else{
                                   result=FloatingException.getRoundOffResultFloat(new Quadruple(src1));
                                   operator2=new Quadruple(src1);
                                   exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator2,true));
                               }
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               int nan=FloatingException.getPriorityNan(src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble((int)operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterDouble((int)operands[0], Double.doubleToLongBits(result));
                               }
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fmaxa.d $f0,$f1,$f2",
                       "Floating point absolute value maximum double precision : Set $f0 to double-precision floating point value of maximum value between absolute $f1 and absolute $f2",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000001000011010 ccccc bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               //创建异常数组
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               long src1Raw=Coprocessor1.get64bitValue((int)operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue((int)operands[2]);
                               double src1=Double.longBitsToDouble(src1Raw);
                               double src2=Double.longBitsToDouble(src2Raw);
                               Quadruple operator1=new Quadruple(src1);
                               Quadruple operator2=new Quadruple(src2);
                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)
                                       ||FloatingException.isSNaN(src2Raw)){
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //进行运算
                               Quadruple operator3=new Quadruple(operator2.abs().assignMax(operator1.abs()));
                               //运算后舍入
                               double result;
                               if(operator3.equals(operator2.abs())){
                                   result=FloatingException.getRoundOffResultDouble(new Quadruple(src2));
                                   operator2=new Quadruple(src2);
                                   exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator2,false));
                               }
                               else{
                                   result=FloatingException.getRoundOffResultDouble(new Quadruple(src1));
                                   operator2=new Quadruple(src1);
                                   exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator2,false));
                               }
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               long nan=FloatingException.getPriorityNan(src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble((int)operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterDouble((int)operands[0], Double.doubleToLongBits(result));                               }
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fmina.s $f0,$f1,$f2",
                       "Floating point absolute value minimum single precision : Set $f0 to single-precision floating point value of minimum value between absolute $f1 and absolute $f2",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000001000011101 ccccc bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               //创建异常数组
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue((int)operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue((int)operands[2]);
                               float src1=Float.intBitsToFloat(src1Raw);
                               float src2=Float.intBitsToFloat(src2Raw);
                               Quadruple operator1=new Quadruple(src1);
                               Quadruple operator2=new Quadruple(src2);
                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)
                                       ||FloatingException.isSNaN(src2Raw)){
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               Quadruple operator3=new Quadruple(operator2.abs().assignMin(operator1.abs()));

                               //运算后舍入
                               float result;
                               if(operator3.equals(operator2.abs())){
                                   result=FloatingException.getRoundOffResultFloat(new Quadruple(src2));
                                   operator2=new Quadruple(src2);
                                   exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator2,true));
                               }
                               else{
                                   result=FloatingException.getRoundOffResultFloat(new Quadruple(src1));
                                   operator2=new Quadruple(src1);
                                   exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator2,true));
                               }
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               int nan=FloatingException.getPriorityNan(src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble((int)operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterDouble((int)operands[0], Double.doubleToLongBits(result));
                               }
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fmina.d $f0,$f1,$f2",
                       "Floating point absolute value minimum double precision : Set $f0 to double-precision floating point value of minimum value between absolute $f1 and absolute $f2",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000001000011010 ccccc bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               //创建异常数组
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               long src1Raw=Coprocessor1.get64bitValue((int)operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue((int)operands[2]);
                               double src1=Double.longBitsToDouble(src1Raw);
                               double src2=Double.longBitsToDouble(src2Raw);
                               Quadruple operator1=new Quadruple(src1);
                               Quadruple operator2=new Quadruple(src2);
                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)
                                       ||FloatingException.isSNaN(src2Raw)){
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               Quadruple operator3=new Quadruple(operator2.abs().assignMin(operator1.abs()));

                               //运算后舍入
                               double result;
                               if(operator3.equals(operator2.abs())){
                                   result=FloatingException.getRoundOffResultDouble(new Quadruple(src2));
                                   operator2=new Quadruple(src2);
                                   exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator2,false));
                               }
                               else{
                                   result=FloatingException.getRoundOffResultDouble(new Quadruple(src1));
                                   operator2=new Quadruple(src1);
                                   exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator2,false));
                               }
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               long nan=FloatingException.getPriorityNan(src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble((int)operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterDouble((int)operands[0], Double.doubleToLongBits(result));                               }
                           }
                       }));


       //---------------------------------------F{ABS/NEG}.{S/D}----------------------------------------------//

       instructionList.add(
               new BasicInstruction("fabs.s $f0,$f1",
                       "Floating point absolute value single precision : Set $f0 to single-precision floating point value of absolute value of $f1",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "0000000100010100000001 bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               //创建异常数组
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue((int)operands[1]);
                               float src1=Float.intBitsToFloat(src1Raw);
                               Quadruple operator1=new Quadruple(src1);
                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)){
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //进行运算
                               operator1=operator1.abs();
                               //运算后舍入
                               float result=FloatingException.getRoundOffResultFloat(operator1);
                               //获取例外列表
                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator1,true));
                               //送入异常判断
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               if(FloatingException.isQNaN(src1Raw)){
                                   Coprocessor1.updateRegisterFloat((int)operands[0], src1Raw);
                               }
                               else{
                                   Coprocessor1.updateRegisterFloat((int)operands[0], Float.floatToIntBits(result));
                               }

                           }
                       }));

       instructionList.add(
               new BasicInstruction("fabs.d $f0,$f1",
                       "Floating point absolute value double precision : Set $f0 to double-precision floating point value of absolute value of $f1",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "0000000100010100000010 bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               //创建异常数组
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               long src1Raw=Coprocessor1.get64bitValue((int)operands[1]);
                               double src1=Double.longBitsToDouble(src1Raw);
                               Quadruple operator1=new Quadruple(src1);
                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)){
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //进行运算
                               operator1=operator1.abs();
                               //运算后舍入
                               double result=FloatingException.getRoundOffResultDouble(operator1);
                               //获取例外列表
                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator1,false));
                               //送入异常判断
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               if(FloatingException.isQNaN(src1Raw)){
                                   Coprocessor1.updateRegisterDouble((int)operands[0],src1Raw);
                               }
                               else{
                                   Coprocessor1.updateRegisterDouble((int)operands[0],Double.doubleToLongBits(result));
                               }
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fneg.s $f0,$f1",
                       "Floating point inverse value single precision : Set $f0 to single-precision floating point value of inverse value of $f1",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "0000000100010100000101 bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               //创建异常数组
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue((int)operands[1]);
                               float src1=Float.intBitsToFloat(src1Raw);
                               Quadruple operator1=new Quadruple(src1);
                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)){
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //进行运算
                               operator1.negate();
                               //运算后舍入
                               float result=FloatingException.getRoundOffResultFloat(operator1);
                               //获取例外列表
                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator1,true));
                               //送入异常判断
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               if(FloatingException.isQNaN(src1Raw)){
                                   Coprocessor1.updateRegisterFloat((int)operands[0], src1Raw);
                               }
                               else{
                                   Coprocessor1.updateRegisterFloat((int)operands[0], Float.floatToIntBits(result));
                               }
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fneg.d $f0,$f1",
                       "Floating point inverse value double precision : Set $f0 to double-precision floating point value of inverse value of $f1",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "0000000100010100000110 bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               //创建异常数组
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                                              long src1Raw=Coprocessor1.get64bitValue((int)operands[1]);
                               double src1=Double.longBitsToDouble(src1Raw);
                               Quadruple operator1=new Quadruple(src1);
                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)){
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //进行运算
                               operator1.negate();
                               //运算后舍入
                               double result=FloatingException.getRoundOffResultDouble(operator1);
                               //获取例外列表
                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator1,false));
                               //送入异常判断
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,((int)Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               if(FloatingException.isQNaN(src1Raw)){
                                   Coprocessor1.updateRegisterDouble((int)operands[0],src1Raw);
                               }
                               else{
                                   Coprocessor1.updateRegisterDouble((int)operands[0],Double.doubleToLongBits(result));
                               }
                           }
                       }));


       //---------------------------------------F{SQRT/RECIP/RSQRT}.{S/D}----------------------------------------------//

       instructionList.add(
               new BasicInstruction("fsqrt.s $f0,$f1",
                       "Floating point square root single precision : Set $f0 to single-precision floating point value of square root of $f1",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "0000000100010100010001 bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               //创建异常数组
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue((int)operands[1]);
                               float src1=Float.intBitsToFloat(src1Raw);
                               Quadruple operator1=new Quadruple(src1);
                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)){
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //进行运算
                               operator1.sqrt();
                               //运算后舍入
                               float result=FloatingException.getRoundOffResultFloat(operator1);
                               //获取例外列表
                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator1,true));
                               //送入异常判断
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               if(FloatingException.isQNaN(src1Raw)){
                                   Coprocessor1.updateRegisterFloat((int)operands[0], src1Raw);
                               }
                               else{
                                   Coprocessor1.updateRegisterFloat((int)operands[0], Float.floatToIntBits(result));
                               }
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fsqrt.d $f0,$f1",
                       "Floating point square root double precision : Set $f0 to double-precision floating point value of square root of $f1",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "0000000100010100010010 bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               //创建异常数组
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                                              long src1Raw=Coprocessor1.get64bitValue ((int)operands[1]);
                               double src1=Double.longBitsToDouble(src1Raw);
                               Quadruple operator1=new Quadruple(src1);
                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)){
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //进行运算
                               operator1.sqrt();
                               //运算后舍入
                               double result=FloatingException.getRoundOffResultDouble(operator1);
                               //获取例外列表
                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator1,false));
                               //送入异常判断
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               if(FloatingException.isQNaN(src1Raw)){
                                   Coprocessor1.updateRegisterDouble ((int)operands[0],src1Raw);
                               }
                               else{
                                   Coprocessor1.updateRegisterDouble ((int)operands[0],Double.doubleToLongBits(result));
                               }
                           }
                       }));

       instructionList.add(
               new BasicInstruction("frecip.s $f0,$f1",
                       "Floating point reciprocal single precision : Set $f0 to single-precision floating point value of reciprocal of $f1",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "0000000100010100010101 bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               //创建异常数组
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue ((int)operands[1]);
                               float src1=Float.intBitsToFloat(src1Raw);
                               Quadruple operator1=new Quadruple(src1);
                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)){
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //除数为零异常
                               if(FloatingException.isDivisionByZero(src1)){
                                   exception.add(FloatingException.DIVISION_BY_ZERO);
                               }
                               //进行运算
                               Quadruple operator2=Quadruple.one();
                               operator2.divide(operator1);
                               //运算后舍入
                               float result=FloatingException.getRoundOffResultFloat(operator2);
                               //获取例外列表
                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator2,true));
                               //送入异常判断
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               if(FloatingException.isQNaN(src1Raw)){
                                   Coprocessor1.updateRegisterFloat ((int)operands[0], src1Raw);
                               }
                               else{
                                   Coprocessor1.updateRegisterFloat ((int)operands[0], Float.floatToIntBits(result));
                               }
                           }
                       }));

       instructionList.add(
               new BasicInstruction("frecip.d $f0,$f1",
                       "Floating point reciprocal double precision : Set $f0 to double-precision floating point value of reciprocal of $f1",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "0000000100010100010110 bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               //创建异常数组
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                                              long src1Raw=Coprocessor1.get64bitValue ((int)operands[1]);
                               double src1=Double.longBitsToDouble(src1Raw);
                               Quadruple operator1=new Quadruple(src1);
                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)){
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //除数为零异常
                               if(FloatingException.isDivisionByZero(src1)){
                                   exception.add(FloatingException.DIVISION_BY_ZERO);
                               }
                               //进行运算
                               Quadruple operator2=Quadruple.one();
                               operator2.divide(operator1);
                               //运算后舍入
                               double result=FloatingException.getRoundOffResultDouble(operator2);
                               //获取例外列表
                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator2,false));
                               //送入异常判断
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               if(FloatingException.isQNaN(src1Raw)){
                                   Coprocessor1.updateRegisterDouble ((int)operands[0],src1Raw);
                               }
                               else{
                                   Coprocessor1.updateRegisterDouble ((int)operands[0],Double.doubleToLongBits(result));
                               }
                           }
                       }));

       instructionList.add(
               new BasicInstruction("frsqrt.s $f0,$f1",
                       "Floating point square root reciprocal single precision : Set $f0 to single-precision floating point value of reciprocal of square root of $f1",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "0000000100010100011001 bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               //创建异常数组
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue ((int)operands[1]);
                               float src1=Float.intBitsToFloat(src1Raw);
                               Quadruple operator1=new Quadruple(src1);
                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)){
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //除数为零异常
                               if(FloatingException.isDivisionByZero(src1)){
                                   exception.add(FloatingException.DIVISION_BY_ZERO);
                               }
                               //进行运算
                               Quadruple operator2=Quadruple.one();
                               operator1.sqrt();
                               operator2.divide(operator1);
                               //运算后舍入
                               float result=FloatingException.getRoundOffResultFloat(operator2);
                               //获取例外列表
                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator2,true));
                               //送入异常判断
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               if(FloatingException.isQNaN(src1Raw)){
                                   Coprocessor1.updateRegisterFloat ((int)operands[0], src1Raw);
                               }
                               else{
                                   Coprocessor1.updateRegisterFloat ((int)operands[0], Float.floatToIntBits(result));
                               }
                           }
                       }));

       instructionList.add(
               new BasicInstruction("frsqrt.d $f0,$f1",
                       "Floating point square root reciprocal double precision : Set $f0 to double-precision floating point value of reciprocal of square root of $f1",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "0000000100010100011010 bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               //创建异常数组
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                                              long src1Raw=Coprocessor1.get64bitValue ((int)operands[1]);
                               double src1=Double.longBitsToDouble(src1Raw);
                               Quadruple operator1=new Quadruple(src1);
                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)){
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //除数为零异常
                               if(FloatingException.isDivisionByZero(src1)){
                                   exception.add(FloatingException.DIVISION_BY_ZERO);
                               }
                               //进行运算
                               operator1.sqrt();
                               Quadruple operator2=Quadruple.one();
                               operator2.divide(operator1);
                               //运算后舍入
                               double result=FloatingException.getRoundOffResultDouble(operator2);
                               //获取例外列表
                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator2,false));
                               //送入异常判断
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               if(FloatingException.isQNaN(src1Raw)){
                                   Coprocessor1.updateRegisterDouble ((int)operands[0],src1Raw);
                               }
                               else{
                                   Coprocessor1.updateRegisterDouble ((int)operands[0],Double.doubleToLongBits(result));
                               }
                           }
                       }));


       //---------------------------------------FCOPYSIGN.{S/D}----------------------------------------------//
       instructionList.add(
               new BasicInstruction("fcopysign.s $f0,$f1,$f2",
                       "Floating point symbol copying single precision : Set $f0 to the single-precision floating point value obtained by copying the sign of $f2 to the magnitude of $f1",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000001000100101 ccccc bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               //创建异常数组
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue ((int)operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue ((int)operands[2]);
                               float src1=Float.intBitsToFloat(src1Raw);
                               float src2=Float.intBitsToFloat(src2Raw);
                               Quadruple operator1=new Quadruple(src1);
                               Quadruple operator2=new Quadruple(src2);
                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)
                                       ||FloatingException.isSNaN(src2Raw)){
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //进行运算
                               //如果符号不同就取反
                               if((operator1.isNegative()&&!operator2.isNegative())
                                       ||(!operator1.isNegative()&&operator2.isNegative())){
                                   operator1.negate();
                               }
                               //运算后舍入
                               float result=FloatingException.getRoundOffResultFloat(operator1);

                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator1,true));

                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               int nan=FloatingException.getPriorityNan(src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble ((int)operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterDouble ((int)operands[0], Double.doubleToLongBits(result));
                               }
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fcopysign.d $f0,$f1,$f2",
                       "Floating point symbol copying double precision : Set $f0 to the double-precision floating point value obtained by copying the sign of $f2 to the magnitude of $f1",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000001000100110 ccccc bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               //创建异常数组
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               long src1Raw=Coprocessor1.get64bitValue ((int)operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue ((int)operands[2]);
                               double src1=Double.longBitsToDouble(src1Raw);
                               double src2=Double.longBitsToDouble(src2Raw);
                               Quadruple operator1=new Quadruple(src1);
                               Quadruple operator2=new Quadruple(src2);
                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)
                                       ||FloatingException.isSNaN(src2Raw)){
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //进行运算
                               //如果符号不同就取反
                               if((operator1.isNegative()&&!operator2.isNegative())
                                       ||(!operator1.isNegative()&&operator2.isNegative())){
                                   operator1.negate();
                               }
                               //运算后舍入
                               double result=FloatingException.getRoundOffResultDouble(operator1);

                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator1,false));

                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               long nan=FloatingException.getPriorityNan(src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble ((int)operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterDouble ((int)operands[0], Double.doubleToLongBits(result));                               }
                           }
                       }));


       //---------------------------------------FCLASS.{S/D}----------------------------------------------//

       instructionList.add(
               new BasicInstruction("fclass.s $f0,$f1",
                       "Floating point type judgment single precision : Set $f0 to single-precision floating point value of a series of types of $f1",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "0000000100010100001101  bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               long[] operands = statement.getOperands();
                               int src1Raw=Coprocessor1.get32bitValue ((int)operands[1]);
                               float src1=Float.intBitsToFloat(src1Raw);
                               Quadruple operator1=new Quadruple(src1);
                               //进行运算
                               int result=0;
                               int positiveBias=2;
                               int negativeBias=2+4;
                               boolean isPositive=((Float.floatToRawIntBits(src1)&FloatingException.FLOAT_SIGN_MASK)==0);
                               //SNan
                               if(FloatingException.isSNaN(src1Raw)){
                                   result=1;
                               }
                               //QNan
                               else if(FloatingException.isQNaN(src1Raw)){
                                   result=1<<1;
                               }
                               //positive
                               else{
                                    if(Float.isInfinite(src1)){
                                        result=1<<((isPositive?positiveBias:negativeBias));
                                    }
                                    else if((Float.floatToRawIntBits(src1)&FloatingException.FLOAT_EXPONENT_MASK)!=0){
                                        result=1<<((isPositive?positiveBias:negativeBias)+1);
                                    }
                                    else if((Float.floatToRawIntBits(src1)&FloatingException.FLOAT_EXPONENT_MASK)==0&&src1!=0){
                                        result=1<<((isPositive?positiveBias:negativeBias)+2);
                                    }
                                    else{
                                        result=1<<((isPositive?positiveBias:negativeBias)+3);
                                    }
                               }
                               Coprocessor1.updateRegisterFloat ((int)operands[0], result);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fclass.d $f0,$f1",
                       "Floating point type judgment double precision : Set $f0 to double-precision floating point value of a series of types of $f1",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "0000000100010100001110  bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               long[] operands = statement.getOperands();
                                                              long src1Raw=Coprocessor1.get64bitValue ((int)operands[1]);
                               double src1=Double.longBitsToDouble(src1Raw);
                               Quadruple operator1=new Quadruple(src1);
                               //进行运算
                               long result=0;
                               int positiveBias=2;
                               int negativeBias=2+4;
                               boolean isPositive=((Double.doubleToLongBits(src1)&FloatingException.DOUBLE_SIGN_MASK)==0);
                               //SNan
                               if(FloatingException.isSNaN(src1Raw)){
                                   result=1;
                               }
                               //QNan
                               else if(FloatingException.isQNaN(src1Raw)){
                                   result=1<<1;
                               }
                               //positive
                               else{
                                   if(Double.isInfinite(src1)){
                                       result=1<<((isPositive?positiveBias:negativeBias));
                                   }
                                   else if((Double.doubleToRawLongBits(src1)&FloatingException.DOUBLE_EXPONENT_MASK)!=0){
                                       result=1<<((isPositive?positiveBias:negativeBias)+1);
                                   }
                                   else if((Double.doubleToRawLongBits(src1)&FloatingException.DOUBLE_EXPONENT_MASK)==0&&src1!=0){
                                       result=1<<((isPositive?positiveBias:negativeBias)+2);
                                   }
                                   else{
                                       result=1<<((isPositive?positiveBias:negativeBias)+3);
                                   }
                               }
                               Coprocessor1.updateRegisterDouble ((int)operands[0],result);
                           }
                       }));


       //---------------------------------------FCMP.cond.{S/D}----------------------------------------------//
       //对于Quite相关的指令，会对SNan报异常
       //对于Sign相关的指令，会对QNan报异常
       //但是陷入与否也是取决于使能与否
       //CAF 0x0
       instructionList.add(
               new BasicInstruction("fcmp.caf.s $fcc0,$f1,$f2",
                       "Floating point comparison single precision : Set Coprocessor 1 condition flag specified by immediate to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100000100000 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue ((int)operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue ((int)operands[2]);
                               float src1 = Float.intBitsToFloat(src1Raw);
                               float src2 = Float.intBitsToFloat(src2Raw);
                               Quadruple operator1 = new Quadruple(src1);
                               Quadruple operator2 = new Quadruple(src2);
                               //发信异常检测和静默异常检测
                               if(FloatingException.isSNaN(src1Raw)||FloatingException.isSNaN(src2Raw)) {
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //判断比较结果
                               Coprocessor1.clearConditionFlag ((int)operands[0]);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fcmp.caf.d $fcc0,$f1,$f2",
                       "Floating point comparison double precision : Set Coprocessor 1 condition flag specified by immediate to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100001000000 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               long src1Raw=Coprocessor1.get64bitValue ((int)operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue ((int)operands[2]);
                               double src1 = Double.longBitsToDouble(src1Raw);
                               double src2 = Double.longBitsToDouble(src2Raw);
                               Quadruple operator1 = new Quadruple(src1);
                               Quadruple operator2 = new Quadruple(src2);
                               //发信异常检测和静默异常检测
                               if(FloatingException.isSNaN(src1Raw)||FloatingException.isSNaN(src2Raw)) {
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //判断比较结果
                               Coprocessor1.clearConditionFlag ((int)operands[0]);
                           }
                       }));

       //CUN 0x8
       instructionList.add(
               new BasicInstruction("fcmp.cun.s $fcc0,$f1,$f2",
                       "Floating point comparison single precision : If $f1 is incomparable to $f2 (single-precision), set Coprocessor 1 condition flag specified by immediate to true else set it to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100000101000 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue ((int)operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue ((int)operands[2]);
                               float src1 = Float.intBitsToFloat(src1Raw);
                               float src2 = Float.intBitsToFloat(src2Raw);
                               boolean temp=false;
                               //发信异常检测和静默异常检测
                               if(FloatingException.isSNaN(src1Raw)||FloatingException.isSNaN(src2Raw)) {
                                   exception.add(FloatingException.INVALID_OPERATION);
                                   temp=true;
                               }
                               //进行判断
                               if(FloatingException.isContainQNaN(src1Raw,src2Raw)){
                                   temp=true;
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag ((int)operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag ((int)operands[0]);
                               }


                           }
                       }));

       instructionList.add(
               new BasicInstruction("fcmp.cun.d $fcc0,$f1,$f2",
                       "Floating point comparison double precision : If $f1 is incomparable to $f2 (single-precision), set Coprocessor 1 condition flag specified by immediate to true else set it to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100001001000 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                      long src1Raw=Coprocessor1.get64bitValue ((int)operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue ((int)operands[2]);
                               double src1 = Double.longBitsToDouble(src1Raw);
                               double src2 = Double.longBitsToDouble(src2Raw);
                               boolean temp=false;
                               //发信异常检测和静默异常检测
                               if(FloatingException.isSNaN(src1Raw)||FloatingException.isSNaN(src2Raw)) {
                                   exception.add(FloatingException.INVALID_OPERATION);
                                   temp=true;
                               }
                               //进行判断
                               if(FloatingException.isContainQNaN(src1Raw,src2Raw)){
                                   temp=true;
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag ((int)operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag ((int)operands[0]);
                               }
                           }
                       }));

       //CEQ 0x4
       instructionList.add(
               new BasicInstruction("fcmp.ceq.s $fcc0,$f1,$f2",
                       "Floating point comparison single precision : If $f1 is equal to $f2 (single-precision), set Coprocessor 1 condition flag specified by immediate to true else set it to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100000100100 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue ((int)operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue ((int)operands[2]);
                               float src1 = Float.intBitsToFloat(src1Raw);
                               float src2 = Float.intBitsToFloat(src2Raw);
                               boolean temp=false;
                               //发信异常检测和静默异常检测
                               if(FloatingException.isSNaN(src1Raw)||FloatingException.isSNaN(src2Raw)) {
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //进行判断
                               if(!Float.isNaN(src1)&&!Float.isNaN(src2)&&src1==src2){
                                   temp=true;
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag ((int)operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag ((int)operands[0]);
                               }

                           }
                       }));

       instructionList.add(
               new BasicInstruction("fcmp.ceq.d $fcc0,$f1,$f2",
                       "Floating point comparison double precision : If $f1 is equal to $f2 (single-precision), set Coprocessor 1 condition flag specified by immediate to true else set it to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100001000100 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                      long src1Raw=Coprocessor1.get64bitValue ((int)operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue ((int)operands[2]);
                               double src1 = Double.longBitsToDouble(src1Raw);
                               double src2 = Double.longBitsToDouble(src2Raw);
                               boolean temp=false;
                               //发信异常检测和静默异常检测
                               if(FloatingException.isSNaN(src1Raw)||FloatingException.isSNaN(src2Raw)) {
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //进行判断
                               if(!Double.isNaN(src1)&&!Double.isNaN(src2)&&src1==src2){
                                   temp=true;
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag ((int)operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag ((int)operands[0]);
                               }
                           }
                       }));

       //CUEQ 0xC
       instructionList.add(
               new BasicInstruction("fcmp.cueq.s $fcc0,$f1,$f2",
                       "Floating point comparison single precision : If $f1 is equal or incomparable to $f2 (single-precision), set Coprocessor 1 condition flag specified by immediate to true else set it to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100000101100 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue ((int)operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue ((int)operands[2]);
                               float src1 = Float.intBitsToFloat(src1Raw);
                               float src2 = Float.intBitsToFloat(src2Raw);
                               boolean temp=false;
                               //发信异常检测和静默异常检测
                               if(FloatingException.isSNaN(src1Raw)||FloatingException.isSNaN(src2Raw)) {
                                   exception.add(FloatingException.INVALID_OPERATION);
                                   temp=true;
                               }
                               //进行判断
                               else if( FloatingException.isContainQNaN(src1Raw,src2Raw)||src1==src2 ){
                                   temp=true;
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag ((int)operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag ((int)operands[0]);
                               }

                           }
                       }));

       instructionList.add(
               new BasicInstruction("fcmp.cueq.d $fcc0,$f1,$f2",
                       "Floating point comparison double precision : If $f1 is equal or incomparable to $f2 (single-precision), set Coprocessor 1 condition flag specified by immediate to true else set it to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100001001100 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                      long src1Raw=Coprocessor1.get64bitValue ((int)operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue ((int)operands[2]);
                               double src1 = Double.longBitsToDouble(src1Raw);
                               double src2 = Double.longBitsToDouble(src2Raw);
                               boolean temp=false;
                               //发信异常检测和静默异常检测
                               if(FloatingException.isSNaN(src1Raw)||FloatingException.isSNaN(src2Raw)) {
                                   exception.add(FloatingException.INVALID_OPERATION);
                                   temp=true;
                               }
                               //进行判断
                               else if(FloatingException.isContainQNaN(src1Raw,src2Raw) || src1==src2 ){
                                   temp=true;
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag ((int)operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag ((int)operands[0]);
                               }
                           }
                       }));

       //CLT 0x2
       instructionList.add(
               new BasicInstruction("fcmp.clt.s $fcc0,$f1,$f2",
                       "Floating point comparison single precision : If $f1 is less than $f2 (single-precision), set Coprocessor 1 condition flag specified by immediate to true else set it to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100000100010 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue ((int)operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue ((int)operands[2]);
                               float src1 = Float.intBitsToFloat(src1Raw);
                               float src2 = Float.intBitsToFloat(src2Raw);
                               boolean temp=false;
                               //发信异常检测和静默异常检测
                               if(FloatingException.isSNaN(src1Raw)||FloatingException.isSNaN(src2Raw)) {
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //进行判断
                               if(!Float.isNaN(src1)&&!Float.isNaN(src2)&&src1<src2){
                                   temp=true;
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag ((int)operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag ((int)operands[0]);
                               }

                           }
                       }));

       instructionList.add(
               new BasicInstruction("fcmp.clt.d $fcc0,$f1,$f2",
                       "Floating point comparison double precision : If $f1 is less than $f2 (single-precision), set Coprocessor 1 condition flag specified by immediate to true else set it to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100001000010 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                      long src1Raw=Coprocessor1.get64bitValue ((int)operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue ((int)operands[2]);
                               double src1 = Double.longBitsToDouble(src1Raw);
                               double src2 = Double.longBitsToDouble(src2Raw);
                               boolean temp=false;
                               //发信异常检测和静默异常检测
                               if(FloatingException.isSNaN(src1Raw)||FloatingException.isSNaN(src2Raw)) {
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //进行判断
                               if(!Double.isNaN(src1)&&!Double.isNaN(src2)&&src1<src2){
                                   temp=true;
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag ((int)operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag ((int)operands[0]);
                               }
                           }
                       }));

       //CULT 0xA
       instructionList.add(
               new BasicInstruction("fcmp.cult.s $fcc0,$f1,$f2",
                       "Floating point comparison single precision : If $f1 is incomparable to or less than $f2 (single-precision), set Coprocessor 1 condition flag specified by immediate to true else set it to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100000101010 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue ((int)operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue ((int)operands[2]);
                               float src1 = Float.intBitsToFloat(src1Raw);
                               float src2 = Float.intBitsToFloat(src2Raw);
                               boolean temp=false;
                               //发信异常检测和静默异常检测
                               if(FloatingException.isSNaN(src1Raw)||FloatingException.isSNaN(src2Raw)) {
                                   exception.add(FloatingException.INVALID_OPERATION);
                                   temp=true;
                               }
                               //进行判断
                               else if(FloatingException.isContainQNaN(src1Raw,src2Raw)||src1<src2){
                                   temp=true;
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag ((int)operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag ((int)operands[0]);
                               }

                           }
                       }));

       instructionList.add(
               new BasicInstruction("fcmp.cult.d $fcc0,$f1,$f2",
                       "Floating point comparison double precision : If $f1 is incomparable to or less than $f2 (single-precision), set Coprocessor 1 condition flag specified by immediate to true else set it to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100001001010 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                      long src1Raw=Coprocessor1.get64bitValue ((int)operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue ((int)operands[2]);
                               double src1 = Double.longBitsToDouble(src1Raw);
                               double src2 = Double.longBitsToDouble(src2Raw);
                               boolean temp=false;
                               //发信异常检测和静默异常检测
                               if(FloatingException.isSNaN(src1Raw)||FloatingException.isSNaN(src2Raw)) {
                                   exception.add(FloatingException.INVALID_OPERATION);
                                   temp =true;
                               }
                               //进行判断
                               else if(FloatingException.isContainQNaN(src1Raw,src2Raw)||src1<src2 ){
                                   temp=true;
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag ((int)operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag ((int)operands[0]);
                               }
                           }
                       }));

       //CLE 0x6
       instructionList.add(
               new BasicInstruction("fcmp.cle.s $fcc0,$f1,$f2",
                       "Floating point comparison single precision : If $f1 is equal to or less than $f2 (single-precision), set Coprocessor 1 condition flag specified by immediate to true else set it to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100001000110 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue ((int)operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue ((int)operands[2]);
                               float src1 = Float.intBitsToFloat(src1Raw);
                               float src2 = Float.intBitsToFloat(src2Raw);
                               boolean temp=false;
                               //发信异常检测和静默异常检测
                               if(FloatingException.isSNaN(src1Raw)||FloatingException.isSNaN(src2Raw)) {
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //进行判断
                               if(!Float.isNaN(src1)&&!Float.isNaN(src2)&&src1<=src2){
                                   temp=true;
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag ((int)operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag ((int)operands[0]);
                               }

                           }
                       }));

       instructionList.add(
               new BasicInstruction("fcmp.cle.d $fcc0,$f1,$f2",
                       "Floating point comparison double precision : If $f1 is equal to or less than $f2 (single-precision), set Coprocessor 1 condition flag specified by immediate to true else set it to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100001000110 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                      long src1Raw=Coprocessor1.get64bitValue ((int)operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue ((int)operands[2]);
                               double src1 = Double.longBitsToDouble(src1Raw);
                               double src2 = Double.longBitsToDouble(src2Raw);
                               boolean temp=false;
                               //发信异常检测和静默异常检测
                               if(FloatingException.isSNaN(src1Raw)||FloatingException.isSNaN(src2Raw)) {
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //进行判断
                               if(!Double.isNaN(src1)&&!Double.isNaN(src2)&&src1<=src2){
                                   temp=true;
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag ((int)operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag ((int)operands[0]);
                               }
                           }
                       }));

       //CULE 0xE
       instructionList.add(
               new BasicInstruction("fcmp.cule.s $fcc0,$f1,$f2",
                       "Floating point comparison single precision : If $f1 is incomparable to or equal to or less than $f2 (single-precision), set Coprocessor 1 condition flag specified by immediate to true else set it to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100000101110 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue ((int)operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue ((int)operands[2]);
                               float src1 = Float.intBitsToFloat(src1Raw);
                               float src2 = Float.intBitsToFloat(src2Raw);
                               boolean temp=false;
                               //发信异常检测和静默异常检测
                               if(FloatingException.isSNaN(src1Raw)||FloatingException.isSNaN(src2Raw)) {
                                   exception.add(FloatingException.INVALID_OPERATION);
                                   temp=true;
                               }
                               //进行判断
                               else if( FloatingException.isContainQNaN(src1Raw,src2Raw)||src1<=src2){
                                   temp=true;
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag ((int)operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag ((int)operands[0]);
                               }

                           }
                       }));

       instructionList.add(
               new BasicInstruction("fcmp.cule.d $fcc0,$f1,$f2",
                       "Floating point comparison double precision : If $f1 is incomparable to or equal to or less than $f2 (single-precision), set Coprocessor 1 condition flag specified by immediate to true else set it to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100001001110 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                      long src1Raw=Coprocessor1.get64bitValue ((int)operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue ((int)operands[2]);
                               double src1 = Double.longBitsToDouble(src1Raw);
                               double src2 = Double.longBitsToDouble(src2Raw);
                               boolean temp=false;
                               //发信异常检测和静默异常检测
                               if(FloatingException.isSNaN(src1Raw)||FloatingException.isSNaN(src2Raw)) {
                                   exception.add(FloatingException.INVALID_OPERATION);
                                   temp=true;
                               }
                               //进行判断
                               else if( FloatingException.isContainQNaN(src1Raw,src2Raw)||src1<=src2){
                                   temp=true;
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag ((int)operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag ((int)operands[0]);
                               }
                           }
                       }));

       //CNE 0x10
       instructionList.add(
               new BasicInstruction("fcmp.cne.s $fcc0,$f1,$f2",
                       "Floating point comparison single precision : If $f1 is not equal to $f2 (single-precision), set Coprocessor 1 condition flag specified by immediate to true else set it to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100000110000 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue ((int)operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue ((int)operands[2]);
                               float src1 = Float.intBitsToFloat(src1Raw);
                               float src2 = Float.intBitsToFloat(src2Raw);
                               boolean temp=false;
                               //发信异常检测和静默异常检测
                               if(FloatingException.isSNaN(src1Raw)||FloatingException.isSNaN(src2Raw)) {
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //进行判断
                               if(src1!=src2){
                                   temp=true;
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag ((int)operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag ((int)operands[0]);
                               }

                           }
                       }));

       instructionList.add(
               new BasicInstruction("fcmp.cne.d $fcc0,$f1,$f2",
                       "Floating point comparison double precision : If $f1 is not equal to $f2 (single-precision), set Coprocessor 1 condition flag specified by immediate to true else set it to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100001010000 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                      long src1Raw=Coprocessor1.get64bitValue ((int)operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue ((int)operands[2]);
                               double src1 = Double.longBitsToDouble(src1Raw);
                               double src2 = Double.longBitsToDouble(src2Raw);
                               boolean temp=false;
                               //发信异常检测和静默异常检测
                               if(FloatingException.isSNaN(src1Raw)||FloatingException.isSNaN(src2Raw)) {
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //进行判断
                               if(src1!=src2){
                                   temp=true;
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag ((int)operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag ((int)operands[0]);
                               }
                           }
                       }));

       //COR 0x14
       instructionList.add(
               new BasicInstruction("fcmp.cor.s $fcc0,$f1,$f2",
                       "Floating point comparison single precision : If $f1 is comparable to $f2 (single-precision), set Coprocessor 1 condition flag specified by immediate to true else set it to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100000110100 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue ((int)operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue ((int)operands[2]);
                               float src1 = Float.intBitsToFloat(src1Raw);
                               float src2 = Float.intBitsToFloat(src2Raw);
                               boolean temp=true;
                               //发信异常检测和静默异常检测
                               if(FloatingException.isSNaN(src1Raw)||FloatingException.isSNaN(src2Raw)) {
                                   exception.add(FloatingException.INVALID_OPERATION);
                                   temp=false;
                               }
                               //进行判断
                               if(FloatingException.isContainQNaN(src1Raw,src2Raw)){
                                   temp=false;
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag ((int)operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag ((int)operands[0]);
                               }

                           }
                       }));

       instructionList.add(
               new BasicInstruction("fcmp.cor.d $fcc0,$f1,$f2",
                       "Floating point comparison double precision : If $f1 is comparable to $f2 (single-precision), set Coprocessor 1 condition flag specified by immediate to true else set it to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100001010100 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                      long src1Raw=Coprocessor1.get64bitValue ((int)operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue ((int)operands[2]);
                               double src1 = Double.longBitsToDouble(src1Raw);
                               double src2 = Double.longBitsToDouble(src2Raw);
                               boolean temp=true;
                               //发信异常检测和静默异常检测
                               if(FloatingException.isSNaN(src1Raw)||FloatingException.isSNaN(src2Raw)) {
                                   exception.add(FloatingException.INVALID_OPERATION);
                                   temp=false;
                               }
                               //进行判断
                               if(FloatingException.isContainQNaN(src1Raw,src2Raw)){
                                   temp=false;
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag ((int)operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag ((int)operands[0]);
                               }
                           }
                       }));

       //CUNE 0x18
       instructionList.add(
               new BasicInstruction("fcmp.cune.s $fcc0,$f1,$f2",
                       "Floating point comparison single precision : If $f1 is incomparable or not equal to $f2 (single-precision), set Coprocessor 1 condition flag specified by immediate to true else set it to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100000111000 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue ((int)operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue ((int)operands[2]);
                               float src1 = Float.intBitsToFloat(src1Raw);
                               float src2 = Float.intBitsToFloat(src2Raw);
                               boolean temp=false;
                               //发信异常检测和静默异常检测
                               if(FloatingException.isSNaN(src1Raw)||FloatingException.isSNaN(src2Raw)) {
                                   exception.add(FloatingException.INVALID_OPERATION);
                                   temp=true;
                               }
                               //进行判断
                               if(src1!=src2 || FloatingException.isContainQNaN(src1Raw,src2Raw)){
                                   temp=true;
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag ((int)operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag ((int)operands[0]);
                               }

                           }
                       }));

       instructionList.add(
               new BasicInstruction("fcmp.cune.d $fcc0,$f1,$f2",
                       "Floating point comparison double precision : If $f1 is comparable or not equal to $f2 (single-precision), set Coprocessor 1 condition flag specified by immediate to true else set it to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100001011000 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                      long src1Raw=Coprocessor1.get64bitValue ((int)operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue ((int)operands[2]);
                               double src1 = Double.longBitsToDouble(src1Raw);
                               double src2 = Double.longBitsToDouble(src2Raw);
                               boolean temp=false;
                               //发信异常检测和静默异常检测
                               if(FloatingException.isSNaN(src1Raw)||FloatingException.isSNaN(src2Raw)) {
                                   exception.add(FloatingException.INVALID_OPERATION);
                                   temp=true;
                               }
                               //进行判断
                               if(src1!=src2 || FloatingException.isContainQNaN(src1Raw,src2Raw)){
                                   temp=true;
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag ((int)operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag ((int)operands[0]);
                               }
                           }
                       }));

       //SAF 0x1
       instructionList.add(
               new BasicInstruction("fcmp.saf.s $fcc0,$f1,$f2",
                       "Floating point comparison single precision : Set Coprocessor 1 condition flag specified by immediate to alse",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100000100001 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue ((int)operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue ((int)operands[2]);
                               float src1 = Float.intBitsToFloat(src1Raw);
                               float src2 = Float.intBitsToFloat(src2Raw);
                               //发信异常检测和静默异常检测
                               if(FloatingException.isContainQNaN(src1Raw,src2Raw)) {
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               Coprocessor1.clearConditionFlag ((int)operands[0]);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fcmp.saf.d $fcc0,$f1,$f2",
                       "Floating point comparison double precision : Set Coprocessor 1 condition flag specified by immediate to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100001000001 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                      long src1Raw=Coprocessor1.get64bitValue ((int)operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue ((int)operands[2]);
                               double src1 = Double.longBitsToDouble(src1Raw);
                               double src2 = Double.longBitsToDouble(src2Raw);
                               //发信异常检测和静默异常检测
                               if(FloatingException.isContainQNaN(src1Raw,src2Raw)) {
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               Coprocessor1.clearConditionFlag ((int)operands[0]);
                           }
                       }));

       //SUN 0x9
       instructionList.add(
               new BasicInstruction("fcmp.sun.s $fcc0,$f1,$f2",
                       "Floating point comparison single precision : If $f1 is incomparable to $f2 (single-precision), set Coprocessor 1 condition flag specified by immediate to true else set it to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100000101001 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue ((int)operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue ((int)operands[2]);
                               float src1 = Float.intBitsToFloat(src1Raw);
                               float src2 = Float.intBitsToFloat(src2Raw);
                               boolean temp=false;
                               //发信异常检测和静默异常检测
                               if(FloatingException.isSNaN(src1Raw)||FloatingException.isSNaN(src2Raw)
                                       ||FloatingException.isContainQNaN(src1Raw,src2Raw)) {
                                   if(FloatingException.isContainQNaN(src1Raw,src2Raw)){
                                       exception.add(FloatingException.INVALID_OPERATION);
                                   }
                                   temp=true;
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag ((int)operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag ((int)operands[0]);
                               }

                           }
                       }));

       instructionList.add(
               new BasicInstruction("fcmp.sun.d $fcc0,$f1,$f2",
                       "Floating point comparison double precision : If $f1 is incomparable to $f2 (single-precision), set Coprocessor 1 condition flag specified by immediate to true else set it to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100001001001 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                      long src1Raw=Coprocessor1.get64bitValue ((int)operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue ((int)operands[2]);
                               double src1 = Double.longBitsToDouble(src1Raw);
                               double src2 = Double.longBitsToDouble(src2Raw);
                               boolean temp=false;
                               //发信异常检测和静默异常检测
                               if(FloatingException.isSNaN(src1Raw)||FloatingException.isSNaN(src2Raw)
                                       ||FloatingException.isContainQNaN(src1Raw,src2Raw)) {
                                   if(FloatingException.isContainQNaN(src1Raw,src2Raw)){
                                       exception.add(FloatingException.INVALID_OPERATION);
                                   }
                                   temp=true;
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag ((int)operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag ((int)operands[0]);
                               }
                           }
                       }));

       //SEQ 0x5
       instructionList.add(
               new BasicInstruction("fcmp.seq.s $fcc0,$f1,$f2",
                       "Floating point comparison single precision : If $f1 is equal to $f2 (single-precision), set Coprocessor 1 condition flag specified by immediate to true else set it to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100000100101 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue ((int)operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue ((int)operands[2]);
                               float src1 = Float.intBitsToFloat(src1Raw);
                               float src2 = Float.intBitsToFloat(src2Raw);
                               boolean temp=false;
                               //发信异常检测和静默异常检测
                               if(FloatingException.isContainQNaN(src1Raw,src2Raw)) {
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //进行判断
                               if(src1==src2){
                                   temp=true;
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag ((int)operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag ((int)operands[0]);
                               }

                           }
                       }));

       instructionList.add(
               new BasicInstruction("fcmp.seq.d $fcc0,$f1,$f2",
                       "Floating point comparison double precision : If $f1 is equal to $f2 (single-precision), set Coprocessor 1 condition flag specified by immediate to true else set it to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100001000101 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                      long src1Raw=Coprocessor1.get64bitValue ((int)operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue ((int)operands[2]);
                               double src1 = Double.longBitsToDouble(src1Raw);
                               double src2 = Double.longBitsToDouble(src2Raw);
                               boolean temp=false;
                               //发信异常检测和静默异常检测
                               if(FloatingException.isContainQNaN(src1Raw,src2Raw)) {
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //进行判断
                               if(src1==src2){
                                   temp=true;
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag ((int)operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag ((int)operands[0]);
                               }
                           }
                       }));

       //SUEQ 0xD
       instructionList.add(
               new BasicInstruction("fcmp.sueq.s $fcc0,$f1,$f2",
                       "Floating point comparison single precision : If $f1 is incomparable or equal to $f2 (single-precision), set Coprocessor 1 condition flag specified by immediate to true else set it to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100000101101 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue ((int)operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue ((int)operands[2]);
                               float src1 = Float.intBitsToFloat(src1Raw);
                               float src2 = Float.intBitsToFloat(src2Raw);
                               boolean temp=false;
                               //发信异常检测和静默异常检测
                               if(FloatingException.isSNaN(src1Raw)||FloatingException.isSNaN(src2Raw)
                                       ||FloatingException.isContainQNaN(src1Raw,src2Raw)) {
                                   if(FloatingException.isContainQNaN(src1Raw,src2Raw)){
                                       exception.add(FloatingException.INVALID_OPERATION);
                                   }
                                   temp=true;
                               }
                               //进行判断
                               if(src1==src2){
                                   temp=true;
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag ((int)operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag ((int)operands[0]);
                               }

                           }
                       }));

       instructionList.add(
               new BasicInstruction("fcmp.sueq.d $fcc0,$f1,$f2",
                       "Floating point comparison double precision : If $f1 is incomparable or equal to $f2 (single-precision), set Coprocessor 1 condition flag specified by immediate to true else set it to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100001001101 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                      long src1Raw=Coprocessor1.get64bitValue ((int)operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue ((int)operands[2]);
                               double src1 = Double.longBitsToDouble(src1Raw);
                               double src2 = Double.longBitsToDouble(src2Raw);
                               boolean temp=false;
                               //发信异常检测和静默异常检测
                               if(FloatingException.isSNaN(src1Raw)||FloatingException.isSNaN(src2Raw)
                                       ||FloatingException.isContainQNaN(src1Raw,src2Raw)) {
                                   if(FloatingException.isContainQNaN(src1Raw,src2Raw)){
                                       exception.add(FloatingException.INVALID_OPERATION);
                                   }
                                   temp=true;
                               }
                               //进行判断
                               if(src1==src2){
                                   temp=true;
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag ((int)operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag ((int)operands[0]);
                               }
                           }
                       }));

       //SLT 0x3
       instructionList.add(
               new BasicInstruction("fcmp.slt.s $fcc0,$f1,$f2",
                       "Floating point comparison single precision : If $f1 is less than $f2 (single-precision), set Coprocessor 1 condition flag specified by immediate to true else set it to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100000100011 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue ((int)operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue ((int)operands[2]);
                               float src1 = Float.intBitsToFloat(src1Raw);
                               float src2 = Float.intBitsToFloat(src2Raw);
                               boolean temp=false;
                               //发信异常检测和静默异常检测
                               if(FloatingException.isContainQNaN(src1Raw,src2Raw)) {
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //进行判断
                               if(src1<src2){
                                   temp=true;
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag ((int)operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag ((int)operands[0]);
                               }

                           }
                       }));

       instructionList.add(
               new BasicInstruction("fcmp.slt.d $fcc0,$f1,$f2",
                       "Floating point comparison double precision : If $f1 is less than $f2 (single-precision), set Coprocessor 1 condition flag specified by immediate to true else set it to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100001000011 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                      long src1Raw=Coprocessor1.get64bitValue ((int)operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue ((int)operands[2]);
                               double src1 = Double.longBitsToDouble(src1Raw);
                               double src2 = Double.longBitsToDouble(src2Raw);
                               boolean temp=false;
                               //发信异常检测和静默异常检测
                               if(FloatingException.isContainQNaN(src1Raw,src2Raw)) {
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //进行判断
                               if(src1<src2){
                                   temp=true;
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag ((int)operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag ((int)operands[0]);
                               }
                           }
                       }));

       //SULT 0xB
       instructionList.add(
               new BasicInstruction("fcmp.sult.s $fcc0,$f1,$f2",
                       "Floating point comparison single precision : If $f1 is incomparable to or less than $f2 (single-precision), set Coprocessor 1 condition flag specified by immediate to true else set it to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100000101011 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue ((int)operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue ((int)operands[2]);
                               float src1 = Float.intBitsToFloat(src1Raw);
                               float src2 = Float.intBitsToFloat(src2Raw);
                               boolean temp=false;
                               //发信异常检测和静默异常检测
                               if(FloatingException.isSNaN(src1Raw)||FloatingException.isSNaN(src2Raw)
                                       ||FloatingException.isContainQNaN(src1Raw,src2Raw)) {
                                   if(FloatingException.isContainQNaN(src1Raw,src2Raw)){
                                       exception.add(FloatingException.INVALID_OPERATION);
                                   }
                                   temp=true;
                               }
                               //进行判断
                               if(src1<src2){
                                   temp=true;
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag ((int)operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag ((int)operands[0]);
                               }

                           }
                       }));

       instructionList.add(
               new BasicInstruction("fcmp.sult.d $fcc0,$f1,$f2",
                       "Floating point comparison double precision : If $f1 is incomparable to or less than $f2 (single-precision), set Coprocessor 1 condition flag specified by immediate to true else set it to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100001001011 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                      long src1Raw=Coprocessor1.get64bitValue ((int)operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue ((int)operands[2]);
                               double src1 = Double.longBitsToDouble(src1Raw);
                               double src2 = Double.longBitsToDouble(src2Raw);
                               boolean temp=false;
                               //发信异常检测和静默异常检测
                               if(FloatingException.isSNaN(src1Raw)||FloatingException.isSNaN(src2Raw)
                                       ||FloatingException.isContainQNaN(src1Raw,src2Raw)) {
                                   if(FloatingException.isContainQNaN(src1Raw,src2Raw)){
                                       exception.add(FloatingException.INVALID_OPERATION);
                                   }
                                   temp=true;
                               }
                               //进行判断
                               if(src1<src2){
                                   temp=true;
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag ((int)operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag ((int)operands[0]);
                               }
                           }
                       }));

       //SLE 0x7
       instructionList.add(
               new BasicInstruction("fcmp.sle.s $fcc0,$f1,$f2",
                       "Floating point comparison single precision : If $f1 is equal to or less than $f2 (single-precision), set Coprocessor 1 condition flag specified by immediate to true else set it to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100000100111 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue ((int)operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue ((int)operands[2]);
                               float src1 = Float.intBitsToFloat(src1Raw);
                               float src2 = Float.intBitsToFloat(src2Raw);
                               boolean temp=false;
                               //发信异常检测和静默异常检测
                               if(FloatingException.isContainQNaN(src1Raw,src2Raw)) {
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //进行判断
                               if(src1<=src2){
                                   temp=true;
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag ((int)operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag ((int)operands[0]);
                               }

                           }
                       }));

       instructionList.add(
               new BasicInstruction("fcmp.sle.d $fcc0,$f1,$f2",
                       "Floating point comparison double precision : If $f1 is equal to or less than $f2 (single-precision), set Coprocessor 1 condition flag specified by immediate to true else set it to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100001000111 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                      long src1Raw=Coprocessor1.get64bitValue ((int)operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue ((int)operands[2]);
                               double src1 = Double.longBitsToDouble(src1Raw);
                               double src2 = Double.longBitsToDouble(src2Raw);
                               boolean temp=false;
                               //发信异常检测和静默异常检测
                               if(FloatingException.isContainQNaN(src1Raw,src2Raw)) {
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //进行判断
                               if(src1<=src2){
                                   temp=true;
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag ((int)operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag ((int)operands[0]);
                               }
                           }
                       }));

       //SULE 0xF
       instructionList.add(
               new BasicInstruction("fcmp.sule.s $fcc0,$f1,$f2",
                       "Floating point comparison single precision : If $f1 is incomparable to or equal to or less than $f2 (single-precision), set Coprocessor 1 condition flag specified by immediate to true else set it to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100000101111 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue ((int)operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue ((int)operands[2]);
                               float src1 = Float.intBitsToFloat(src1Raw);
                               float src2 = Float.intBitsToFloat(src2Raw);
                               boolean temp=false;
                               //发信异常检测和静默异常检测
                               if(FloatingException.isSNaN(src1Raw)||FloatingException.isSNaN(src2Raw)
                                       ||FloatingException.isContainQNaN(src1Raw,src2Raw)) {
                                   if(FloatingException.isContainQNaN(src1Raw,src2Raw)){
                                       exception.add(FloatingException.INVALID_OPERATION);
                                   }
                                   temp=true;
                               }
                               //进行判断
                               if(src1<=src2){
                                   temp=true;
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag ((int)operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag ((int)operands[0]);
                               }

                           }
                       }));

       instructionList.add(
               new BasicInstruction("fcmp.sule.d $fcc0,$f1,$f2",
                       "Floating point comparison double precision : If $f1 is incomparable to or equal to or less than $f2 (single-precision), set Coprocessor 1 condition flag specified by immediate to true else set it to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100001001111 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                      long src1Raw=Coprocessor1.get64bitValue ((int)operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue ((int)operands[2]);
                               double src1 = Double.longBitsToDouble(src1Raw);
                               double src2 = Double.longBitsToDouble(src2Raw);
                               boolean temp=false;
                               //发信异常检测和静默异常检测
                               if(FloatingException.isSNaN(src1Raw)||FloatingException.isSNaN(src2Raw)
                                       ||FloatingException.isContainQNaN(src1Raw,src2Raw)) {
                                   if(FloatingException.isContainQNaN(src1Raw,src2Raw)){
                                       exception.add(FloatingException.INVALID_OPERATION);
                                   }
                                   temp=true;
                               }
                               //进行判断
                               if(src1<=src2){
                                   temp=true;
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag ((int)operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag ((int)operands[0]);
                               }
                           }
                       }));

       //SNE 0x11
       instructionList.add(
               new BasicInstruction("fcmp.sne.s $fcc0,$f1,$f2",
                       "Floating point comparison single precision : If $f1 is not equal to or less than $f2 (single-precision), set Coprocessor 1 condition flag specified by immediate to true else set it to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100000110001 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue ((int)operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue ((int)operands[2]);
                               float src1 = Float.intBitsToFloat(src1Raw);
                               float src2 = Float.intBitsToFloat(src2Raw);
                               boolean temp=false;
                               //发信异常检测和静默异常检测
                               if(FloatingException.isContainQNaN(src1Raw,src2Raw)){
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //进行判断
                               if(src1!=src2){
                                   temp=true;
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag ((int)operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag ((int)operands[0]);
                               }

                           }
                       }));

       instructionList.add(
               new BasicInstruction("fcmp.sne.d $fcc0,$f1,$f2",
                       "Floating point comparison double precision : If $f1 is not equal to or less than $f2 (single-precision), set Coprocessor 1 condition flag specified by immediate to true else set it to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100001010001 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                      long src1Raw=Coprocessor1.get64bitValue ((int)operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue ((int)operands[2]);
                               double src1 = Double.longBitsToDouble(src1Raw);
                               double src2 = Double.longBitsToDouble(src2Raw);
                               boolean temp=false;
                               //发信异常检测和静默异常检测
                               if(FloatingException.isContainQNaN(src1Raw,src2Raw)) {
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //进行判断
                               if(src1!=src2){
                                   temp=true;
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag ((int)operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag ((int)operands[0]);
                               }
                           }
                       }));

       //SOR 0x15
       instructionList.add(
               new BasicInstruction("fcmp.sor.s $fcc0,$f1,$f2",
                       "Floating point comparison single precision : If $f1 is comparable to $f2 (single-precision), set Coprocessor 1 condition flag specified by immediate to true else set it to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100000110101 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue ((int)operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue ((int)operands[2]);
                               float src1 = Float.intBitsToFloat(src1Raw);
                               float src2 = Float.intBitsToFloat(src2Raw);
                               boolean temp=true;
                               //发信异常检测和静默异常检测
                               if(FloatingException.isSNaN(src1Raw)||FloatingException.isSNaN(src2Raw)
                                       ||FloatingException.isContainQNaN(src1Raw,src2Raw)) {
                                   exception.add(FloatingException.INVALID_OPERATION);
                                   temp=false;
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag ((int)operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag ((int)operands[0]);
                               }

                           }
                       }));

       instructionList.add(
               new BasicInstruction("fcmp.sor.d $fcc0,$f1,$f2",
                       "Floating point comparison double precision : If $f1 is comparable to $f2 (single-precision), set Coprocessor 1 condition flag specified by immediate to true else set it to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100001010101 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                      long src1Raw=Coprocessor1.get64bitValue ((int)operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue ((int)operands[2]);
                               double src1 = Double.longBitsToDouble(src1Raw);
                               double src2 = Double.longBitsToDouble(src2Raw);
                               boolean temp=true;
                               //发信异常检测和静默异常检测
                               if(FloatingException.isSNaN(src1Raw)||FloatingException.isSNaN(src2Raw)
                                       ||FloatingException.isContainQNaN(src1Raw,src2Raw)) {
                                   exception.add(FloatingException.INVALID_OPERATION);
                                   temp=false;
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag ((int)operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag ((int)operands[0]);
                               }
                           }
                       }));

       //SUNE 0x19
       instructionList.add(
               new BasicInstruction("fcmp.sune.s $fcc0,$f1,$f2",
                       "Floating point comparison single precision : If $f1 is incomparable to or not equal to $f2 (single-precision), set Coprocessor 1 condition flag specified by immediate to true else set it to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100000111001 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue ((int)operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue ((int)operands[2]);
                               float src1 = Float.intBitsToFloat(src1Raw);
                               float src2 = Float.intBitsToFloat(src2Raw);
                               boolean temp=false;
                               //发信异常检测和静默异常检测
                               if(FloatingException.isSNaN(src1Raw)||FloatingException.isSNaN(src2Raw)
                                       ||FloatingException.isContainQNaN(src1Raw,src2Raw)) {
                                   if(FloatingException.isContainQNaN(src1Raw,src2Raw)){
                                       exception.add(FloatingException.INVALID_OPERATION);
                                   }
                                   temp=true;
                               }
                               //进行判断
                               if(src1!=src2){
                                   temp=true;
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag ((int)operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag ((int)operands[0]);
                               }

                           }
                       }));

       instructionList.add(
               new BasicInstruction("fcmp.sune.d $fcc0,$f1,$f2",
                       "Floating point comparison double precision : If $f1 is incomparable to or not equal to $f2 (single-precision), set Coprocessor 1 condition flag specified by immediate to true else set it to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100001011001 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                      long src1Raw=Coprocessor1.get64bitValue ((int)operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue ((int)operands[2]);
                               double src1 = Double.longBitsToDouble(src1Raw);
                               double src2 = Double.longBitsToDouble(src2Raw);
                               boolean temp=false;
                               //发信异常检测和静默异常检测
                               if(FloatingException.isSNaN(src1Raw)||FloatingException.isSNaN(src2Raw)
                                       ||FloatingException.isContainQNaN(src1Raw,src2Raw)) {
                                   if(FloatingException.isContainQNaN(src1Raw,src2Raw)){
                                       exception.add(FloatingException.INVALID_OPERATION);
                                   }
                                   temp=true;
                               }
                               //进行判断
                               if(src1!=src2){
                                   temp=true;
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag ((int)operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag ((int)operands[0]);
                               }
                           }
                       }));


       //---------------------------------------FCVT.S.D / FCVT.D.S----------------------------------------------//
       instructionList.add(
               new BasicInstruction("fcvt.s.d $f0,$f1",
                       "Floating point transformation single precision : Set $f0 to single-precision floating point value of $f1",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "0000000100011001000110 bbbbb aaaaa",
                       new SimulationCode() {
                            public void simulate(ProgramStatement statement) throws ProcessingException {
                            long[] operands = statement.getOperands();
                            ArrayList<Integer> exception = new ArrayList<>();
                            long src1Raw=Coprocessor1.get64bitValue ((int)operands[1]);
                            double src1 = Double.longBitsToDouble(src1Raw);
                            Quadruple operator1 = new Quadruple(src1);
                            //非法操作异常
                                if (FloatingException.isSNaN(src1Raw)) {
                                    exception.add(FloatingException.INVALID_OPERATION);
                                }
                                //运算后舍入
                                float result = (float) src1;
                                //获取例外列表
                                exception.addAll(FloatingException.getExceptionList(new Quadruple(result), operator1,true));
                                //送入异常判断
                                int ex = FloatingException.isFloatingTrapIn(exception);
                                if (ex != -1) {
                                    throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                                }
                                if(FloatingException.isSNaN(src1Raw)){
                                    Coprocessor1.updateRegisterFloat ((int)operands[0], FloatingException.getQNaNFromSNanNarrow(src1Raw));
                                }
                                else{
                                    Coprocessor1.updateRegisterFloat ((int)operands[0], Float.floatToIntBits(result));
                                }
                            }
                       }));

       instructionList.add(
               new BasicInstruction("fcvt.d.s $f0,$f1",
                       "Floating point transformation double precision : Set $f0 to double-precision floating point value of $f1",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "0000000100011001001001 bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue ((int)operands[1]);
                               float src1=Float.intBitsToFloat(src1Raw);
                               Quadruple operator1 = new Quadruple(src1);
                               //非法操作异常
                               if (FloatingException.isSNaN(src1Raw)) {
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //运算后舍入
                               double result = src1;
                               //获取例外列表
                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result), operator1,false));
                               //送入异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               if(FloatingException.isSNaN(src1Raw)){
                                   Coprocessor1.updateRegisterDouble ((int)operands[0], FloatingException.getQNaNFromSNanWide(src1Raw));
                               }
                               else{
                                   Coprocessor1.updateRegisterDouble ((int)operands[0], Double.doubleToLongBits(result));
                               }
                           }
                       }));


       //---------------------------------------FFINT.{S/D}.W / FTINT.W.{S/D}----------------------------------------------//
       instructionList.add(
               new BasicInstruction("ffint.s.w $f0,$f1",
                       "Floating point transformation from integer : Set $f0 to single-precision floating point value of $f1",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "0000000100011101000100 bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1=Coprocessor1.get32bitValue ((int)operands[1]);
                               Quadruple operator1=new Quadruple(src1);
                               //非法操作异常
                               if(FloatingException.isSNaN(src1)){
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //运算后舍入
                               float result=(float) src1;
                               //获取例外列表
                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator1,true));
                               //送入异常判断
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               Coprocessor1.updateRegisterFloat ((int)operands[0], Float.floatToIntBits(result));
                           }
                       }));

       instructionList.add(
               new BasicInstruction("ffint.d.w $f0,$f1",
                       "Floating point transformation from integer : Set $f0 to double-precision floating point value of $f1",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "0000000100011101001000 bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1=Coprocessor1.get32bitValue ((int)operands[1]);
                               Quadruple operator1=new Quadruple(src1);
                               //非法操作异常
                               if(FloatingException.isSNaN(src1)){
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //运算后舍入
                               double result=(double) src1;
                               //获取例外列表
                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator1,false));
                               //送入异常判断
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               Coprocessor1.updateRegisterDouble ((int)operands[0],Double.doubleToLongBits(result));
                           }
                       }));

       instructionList.add(
               new BasicInstruction("ftint.s.w $f0,$f1",
                       "Floating point transformation from single precision : Set $f0 to integer value of $f1",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "0000000100011011000001 bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                                              int src1Raw=Coprocessor1.get32bitValue ((int)operands[1]);
                               float src1=Float.intBitsToFloat(src1Raw);
                               Quadruple operator1=new Quadruple(src1);
                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)){
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //运算后舍入
                               int result;
                               switch ((int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8){
                                   case 0->{
                                       result=roundToNearestEven(src1);
                                   }
                                   case 1->{
                                       result=(int)Math.floor(src1);
                                   }
                                   case 2->{
                                       result=(int)Math.ceil(src1);
                                   }
                                   default->{
                                       result=(int)src1;
                                   }
                               }

                               //获取例外列表
                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator1,true));
                               //送入异常判断
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               Coprocessor1.updateRegisterFloat ((int)operands[0], result);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("ftint.d.w $f0,$f1",
                       "Floating point transformation from double precision : Set $f0 to integer value of $f1",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "0000000100011011000010 bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                                              long src1Raw=Coprocessor1.get64bitValue ((int)operands[1]);
                               double src1=Double.longBitsToDouble(src1Raw);
                               Quadruple operator1=new Quadruple(src1);
                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)){
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //运算后舍入
                               int result;
                               switch ((int)(Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8) {
                                   case 0 -> {
                                       result = roundToNearestEven(src1);
                                   }
                                   case 1 -> {
                                       result = (int) Math.floor(src1);
                                   }
                                   case 2 -> {
                                       result = (int) Math.ceil(src1);
                                   }
                                   default -> {
                                       result = (int) src1;
                                   }
                               }
                               //获取例外列表
                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator1,false));
                               //送入异常判断
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               Coprocessor1.updateRegisterFloat ((int)operands[0],result);
                           }
                       }));


       //---------------------------------------FTINT{RM/RP/RZ/RNE}.W.{S/D}----------------------------------------------//
       //向负无穷方向舍入
       instructionList.add(
               new BasicInstruction("ftintrm.w.s $f0,$f1",
                       "Floating point transformation from single precision : Set $f0 to integer value of $f1 (round towards negative infinity)",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "0000000100011010000001 bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                                              int src1Raw=Coprocessor1.get32bitValue ((int)operands[1]);
                               float src1=Float.intBitsToFloat(src1Raw);
                               Quadruple operator1=new Quadruple(src1);

                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)){
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //运算后舍入
                               int result= (int) Math.floor(src1);
                               //获取例外列表
                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator1,true));
                               //送入异常判断
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               Coprocessor1.updateRegisterFloat ((int)operands[0], result);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("ftintrm.w.d $f0,$f1",
                       "Floating point transformation from double precision : Set $f0 to integer value of $f1 (round towards negative infinity)",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "0000000100011010000010 bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                                              long src1Raw=Coprocessor1.get64bitValue ((int)operands[1]);
                               double src1=Double.longBitsToDouble(src1Raw);
                               Quadruple operator1=new Quadruple(src1);

                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)){
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //运算后舍入
                               int result= (int) Math.floor(src1);
                               //获取例外列表
                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator1,false));
                               //送入异常判断
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               Coprocessor1.updateRegisterFloat ((int)operands[0], result);
                           }
                       }));

       //向正无穷方向舍入
       instructionList.add(
               new BasicInstruction("ftintrp.w.s $f0,$f1",
                       "Floating point transformation from single precision : Set $f0 to integer value of $f1 (round towards positive infinity)",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "0000000100011010010001 bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                                              int src1Raw=Coprocessor1.get32bitValue ((int)operands[1]);
                               float src1=Float.intBitsToFloat(src1Raw);
                               Quadruple operator1=new Quadruple(src1);

                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)){
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //运算后舍入
                               int result= (int) Math.ceil(src1);
                               //获取例外列表
                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator1,true));
                               //送入异常判断
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               Coprocessor1.updateRegisterFloat ((int)operands[0], result);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("ftintrp.w.d $f0,$f1",
                       "Floating point transformation from double precision : Set $f0 to integer value of $f1 (round towards positive infinity)",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "0000000100011010010010 bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                                              long src1Raw=Coprocessor1.get64bitValue ((int)operands[1]);
                               double src1=Double.longBitsToDouble(src1Raw);
                               Quadruple operator1=new Quadruple(src1);

                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)){
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //运算后舍入
                               int result= (int) Math.ceil(src1);
                               //获取例外列表
                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator1,false));
                               //送入异常判断
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               Coprocessor1.updateRegisterFloat ((int)operands[0], result);
                           }
                       }));

       //向零方向舍入
       instructionList.add(
               new BasicInstruction("ftintrz.w.s $f0,$f1",
                       "Floating point transformation from single precision : Set $f0 to integer value of $f1 (round towards zero)",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "0000000100011010100001 bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                                              int src1Raw=Coprocessor1.get32bitValue ((int)operands[1]);
                               float src1=Float.intBitsToFloat(src1Raw);
                               Quadruple operator1=new Quadruple(src1);

                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)){
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //运算后舍入
                               int result= (int) src1;
                               //获取例外列表
                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator1,true));
                               //送入异常判断
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               Coprocessor1.updateRegisterFloat ((int)operands[0], result);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("ftintrz.w.d $f0,$f1",
                       "Floating point transformation from double precision : Set $f0 to integer value of $f1 (round towards zero)",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "0000000100011010100010 bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                                              long src1Raw=Coprocessor1.get64bitValue ((int)operands[1]);
                               double src1=Double.longBitsToDouble(src1Raw);
                               Quadruple operator1=new Quadruple(src1);

                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)){
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //运算后舍入
                               int result= (int) src1;
                               //获取例外列表
                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator1,false));
                               //送入异常判断
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               Coprocessor1.updateRegisterFloat ((int)operands[0], result);
                           }
                       }));

       //向最近的偶数方向舍入
       instructionList.add(
               new BasicInstruction("ftintrne.w.s $f0,$f1",
                       "Floating point transformation from single precision : Set $f0 to integer value of $f1 (round to the nearest even)",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "0000000100011010110001 bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                                              int src1Raw=Coprocessor1.get32bitValue ((int)operands[1]);
                               float src1=Float.intBitsToFloat(src1Raw);
                               Quadruple operator1=new Quadruple(src1);

                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)){
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //运算后舍入
                               int result= InstructionSet.roundToNearestEven(src1);
                               //获取例外列表
                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator1,true));
                               //送入异常判断
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               Coprocessor1.updateRegisterFloat ((int)operands[0], result);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("ftintrne.w.d $f0,$f1",
                       "Floating point transformation from double precision : Set $f0 to integer value of $f1 (round to the nearest even)",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "0000000100011010110010 bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               long[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                                              long src1Raw=Coprocessor1.get64bitValue ((int)operands[1]);
                               double src1=Double.longBitsToDouble(src1Raw);
                               Quadruple operator1=new Quadruple(src1);

                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)){
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //运算后舍入
                               int result= InstructionSet.roundToNearestEven(src1);
                               //获取例外列表
                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator1,false));
                               //送入异常判断
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(int)(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               Coprocessor1.updateRegisterFloat ((int)operands[0], result);
                           }
                       }));


        //---------------------------------------浮点搬运指令----------------------------------------------//
       //---------------------------------------FMOV.{S/D}----------------------------------------------//
       instructionList.add(
               new BasicInstruction("fmov.s $f0,$f1",
                       "Single precision assignment: Set a 32bit value of $f0 to a 32bit single-precision floating-point value of $f1",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "0000000100010100100101 bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               long[] operands = statement.getOperands();
                               Coprocessor1.updateRegisterFloat ((int)operands[0], Coprocessor1.get32bitValue ((int)operands[1]));
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fmov.d $f0,$f1",
                       "Double precision assignment: Set a 64bit value of $f0 to a 64bit double-precision floating-point value of $f1",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "0000000100010100100110 bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               //创建异常数组
                               long[] operands = statement.getOperands();
                               Coprocessor1.updateRegisterDouble ((int)operands[0], Coprocessor1.get64bitValue ((int)operands[1]));
                           }
                       }));
                //---------------------------------------FSEL----------------------------------------------//
       instructionList.add(
               new BasicInstruction("fsel $f0,$f1,$f2,$fcc0",
                       "Conditional assignment: If the value of $t1 is equal to 0, the value of $f1 is written to $f0, otherwise the value of $f2 is written to $f0",
                       BasicInstructionFormat.FOUR_R_TYPE,
                       "000011010000 00 ddd ccccc bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               long[] operands = statement.getOperands();
                               if (Coprocessor1.getConditionFlag ((int)operands[3])== 0) {
                                   Coprocessor1.updateRegisterDouble ((int)operands[0], Coprocessor1.get64bitValue ((int)operands[1]));
                               } else {
                                   Coprocessor1.updateRegisterDouble ((int)operands[0], Coprocessor1.get64bitValue ((int)operands[2]));
                               }
                           }
                       }));
                //---------------------------------------MOVGR2FR.W,MOVGR2FRH.W----------------------------------------------//
       instructionList.add(
               new BasicInstruction("movgr2fr.w $f0,$t1",
                       "Low 32bit assignment: The $t1 value is written into the low 32 bit of $f0, and the $f0 high 32 bit value is uncertain if the $f0 bit width is 64 bits",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "0000000100010100101001 bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long rjValue = RegisterFile64.getValue ((int)operands[1]);
                               //将rj的值的低32位写入到浮点寄存器fd中
                               Coprocessor1.updateRegisterDouble ((int)operands[0], rjValue);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("movgr2frh.w $f0,$t1",
                       "High 32bit assignment: When the $t1 value is written to the high 32 bit of $f0, the low 32 bit value of $f0 is unchanged",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "0000000100010100101011 bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long rjValue = RegisterFile64.getValue ((int)operands[1]);
                               //从浮点寄存器fd获取低32位值
                               int fdLow = Coprocessor1.get32bitValue ((int)operands[0]);
                               //将rj的值的高32位写入到浮点寄存器fd中
                               long fdHigh = ((rjValue)<<32) + (fdLow);
                               Coprocessor1.updateRegisterDouble ((int)operands[0], fdHigh);
                           }
                       }));
//---------------------------------------MOVFR2GR.S,MOVFRH2GR.S----------------------------------------------//
       instructionList.add(
               new BasicInstruction("movfr2gr.s $t1,$f2",
                       "Floating point low 32 bits are assigned to general register: Set the low 32 bits of $f2 to $t1",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "0000000100010100101101 bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               long[] operands = statement.getOperands();
                               int low32Bits = Float.floatToIntBits(Coprocessor1.get32bitValue ((int)operands[1]));
                               RegisterFile64.updateRegister ((int)operands[0], low32Bits);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("movgr2fr.d $f0,$t1",
                       "64-bit assignment: The $t1 value is written into $f0",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "0000000100010100101101 bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long rjValue = RegisterFile64.getValue((int)operands[1]);
                               Coprocessor1.updateRegisterDouble((int)operands[0], rjValue);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("movgr2frh.d $f0,$t1",
                       "High 64bit assignment: When $t1 value is written to high 64 bit of $f0, low 64 bit value of $f0 is unchanged",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "0000000100010100101111 bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               long rjValue = RegisterFile64.getValue((int)operands[1]);
                               long fdValue = Coprocessor1.get64bitValue((int)operands[0]);
                               long fdResult = ((rjValue & 0xFFFFFFFFL) << 32) | (fdValue & 0xFFFFFFFFL);
                               Coprocessor1.updateRegisterDouble((int)operands[0], fdResult);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("movfrh2gr.s $t1,$f2",
                       "Floating point high 32 bits are assigned to general register: Set the high 32 bits of $f2 to $t1",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "0000000100010100101111 bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               long[] operands = statement.getOperands();
                               int high32Bits = Float.floatToIntBits(Coprocessor1.get64bitValue ((int)operands[1]) >> 32);
                               RegisterFile64.updateRegister ((int)operands[0], high32Bits);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("movfr2gr.d $t1,$f2",
                       "Floating point low 64 bits are assigned to general register: Set the low 64 bits of $f2 to $t1",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "0000000100010100101110 bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               long[] operands = statement.getOperands();
                               long low64Bits = Coprocessor1.get64bitValue((int)operands[1]);
                               RegisterFile64.updateRegister((int)operands[0], low64Bits);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("movfrh2gr.d $t1,$f2",
                       "Floating point high 32 bits are assigned to general register: Set the high 32 bits of $f2 to $t1",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "0000000100010100110001 bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               long[] operands = statement.getOperands();
                               long fdValue = Coprocessor1.get64bitValue((int)operands[1]);
                               long high32Bits = (fdValue >> 32) & 0xFFFFFFFFL;
                               RegisterFile64.updateRegister((int)operands[0], high32Bits);
                           }
                       }));
        //---------------------------------------MOVGR2FCSR,MOVFCSR2GR---------------------------------------------//
       instructionList.add(
               new BasicInstruction("movgr2fcsr $fcsr0,$t1",
                       "Floating point control state register assignment: Set the 32-bit value of the register indicated by $f0 to $f1",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "0000000100010100110000 bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               long[] operands = statement.getOperands();
                               if ((int)operands[0]!=0){
                                   Coprocessor0.updateRegister ((int)operands[0],RegisterFile64.getValue ((int)operands[1]));
                               }
                               else{
                                   Coprocessor0.updateRegister(1,RegisterFile64.getValue ((int)operands[1]));
                                   Coprocessor0.updateRegister(2,RegisterFile64.getValue ((int)operands[1]));
                                   Coprocessor0.updateRegister(3,RegisterFile64.getValue ((int)operands[1]));
                               }
                           }
                       }));

       instructionList.add(
               new BasicInstruction("movfcsr2gr $t0,$fcsr0",
                       "floating point control status register does not exist: If the register indicated by $f1 does not exist, the result is uncertain",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "0000000100010100110010 bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               long[] operands = statement.getOperands();
                               RegisterFile64.updateRegister ((int)operands[0],Coprocessor0.getValue ((int)operands[1]));
                           }
                       }));
            //---------------------------------------MOVFR2CF,MOVCF2FR---------------------------------------------//
       instructionList.add(
               new BasicInstruction("movfr2cf $fcc0,$f1",
                       "The lowest one bit assignment of the floating point register: Set the lowest bit value of the floating point register $f1 to $t0",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "0000000100010100110100 bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               int lowestBit = Coprocessor1.get32bitValue ((int)operands[1]) & 0x1; //获取浮点寄存器$f1的最低一位的值
                               if(lowestBit==1){
                                   Coprocessor1.setConditionFlag ((int)operands[0]);//将最低一位的值写入条件标志寄存器$cd
                               }
                               else{
                                   Coprocessor1.clearConditionFlag ((int)operands[0]);
                               }
                           }
                       }));

       instructionList.add(
               new BasicInstruction("movcf2fr $f0,$fcc1",
                       "The lowest one-bit assignment of the condition flag register: Set the value of the floating-point register $t1 to the lowest bit of $f0",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "0000000100010100110101 00 bbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               int lowestBit = Coprocessor1.getConditionFlag ((int)operands[1]);
                               Coprocessor1.updateRegisterDouble ((int)operands[0], lowestBit);
                           }
                       }));
            //---------------------------------------MOVGR2CF,MOVCF2GR---------------------------------------------//
       instructionList.add(
               new BasicInstruction("movgr2cf $fcc0,$t1",
                       "The lowest one-bit assignment of the common register: Set the lowest bit value of the common register $t1 to $t0",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "0000000100010100110110 bbbbb 00 aaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               long[] operands = statement.getOperands();
                               int lowestBit = (int)RegisterFile64.getValue ((int)operands[1]) & 0x1;
                               if(lowestBit==1){
                                   Coprocessor1.setConditionFlag ((int)operands[0]);//将最低一位的值写入条件标志寄存器$cd
                               }
                               else{
                                   Coprocessor1.clearConditionFlag ((int)operands[0]);
                               }
                           }
                       }));

       instructionList.add(
               new BasicInstruction("movcf2gr $t0,$fcc1",
                       "The lowest one-bit value is assigned to the universal register: Set the value of the common register $t1 to the lowest bit of $t0 ",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "0000000100010100110110 00 bbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               long[] operands = statement.getOperands();
                               int lowestBit = Coprocessor1.getConditionFlag ((int)operands[1]);
                               RegisterFile64.updateRegister ((int)operands[0], lowestBit);
                           }
                       }));
       //---------------------------------------浮点分支指令----------------------------------------------//
//---------------------------------------BCEQZ,BCNEZ---------------------------------------------//
       instructionList.add(
               new BasicInstruction("bceqz $fcc0,label",
                       ": Equals to 0 to branch to the target address: Set $t1 to Program Counter (return address) then jump to statement at the address of the immediate number plus register ",
                       BasicInstructionFormat.FLOAT_BRANCH_TYPE,
                       "010010 bbbbb bbbbb bbbbb b 00 aaa bbbbb",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               long[] operands = statement.getOperands();
                               if (Coprocessor1.getConditionFlag ((int)operands[0])== 0) {
                                   processBranch ((int)operands[1]);
                               }
                           }
                       }));

       instructionList.add(
               new BasicInstruction("bcnez $fcc0,label",
                       ": Not equals to 0 to branch to the target address: Set $t1 to Program Counter (return address) then jump to statement at the address of the immediate number plus register",
                       BasicInstructionFormat.FLOAT_BRANCH_TYPE,
                       "010010 bbbbb bbbbb bbbbb b 01 aaa bbbbb",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               long[] operands = statement.getOperands();
                               if (Coprocessor1.getConditionFlag ((int)operands[0])!= 0) {
                                   processBranch ((int)operands[1]);
                               }
                           }
                       }));
       //---------------------------------------浮点普通访存指令----------------------------------------------//
//----------------------------------FLD.{S/D},FST.{S/D}----------------------------------------------//
       //-----------------------------------------------------------------------------------------------------//

       addMissingBaseIntegerInstructions();

       addPseudoInstructions();

      ////////////// GET AND CREATE LIST OF SYSCALL FUNCTION OBJECTS
      ////////////// ////////////////////
      syscallLoader = new SyscallLoader();
      syscallLoader.loadSyscalls();

      // Initialization step. Create token list for each instruction example. This is
      // used by parser to determine user program correct syntax.
      for (int i = 0; i < instructionList.size(); i++) {
         Instruction inst = (Instruction) instructionList.get(i);
         inst.createExampleTokenList();
         // if (Globals.debug) {
         // System.out.print("TokenList :");
         // System.out.println(inst.getTokenList().toTypeString());
         // }
      }

      HashMap maskMap = new HashMap();
      ArrayList matchMaps = new ArrayList();
      for (int i = 0; i < instructionList.size(); i++) {
         Object rawInstr = instructionList.get(i);
         if (rawInstr instanceof BasicInstruction) {
            BasicInstruction basic = (BasicInstruction) rawInstr;
            Integer mask = Integer.valueOf(basic.getOpcodeMask());
            Integer match = Integer.valueOf(basic.getOpcodeMatch());
            HashMap matchMap = (HashMap) maskMap.get(mask);
            if (matchMap == null) {
               matchMap = new HashMap();
               maskMap.put(mask, matchMap);
               matchMaps.add(new MatchMap(mask, matchMap));
            }
            matchMap.put(match, basic);
         }
      }
      Collections.sort(matchMaps);
      this.opcodeMatchMaps = matchMaps;
   }

   private void addMissingBaseIntegerInstructions() {
      addRI("addu16i.d $t1,$t2,-1000", "Add sign-extended si16 shifted left by 16 to rj",
            "000100 cccccccccccccccc bbbbb aaaaa", new SimulationCode() {
               public void simulate(ProgramStatement statement) throws ProcessingException {
                  long[] o = statement.getOperands();
                  RegisterFile64.updateRegister((int)o[0], RegisterFile64.getValue((int)o[1]) + (signExtend(o[2], 16) << 16));
               }
            });

      add4R("alsl.w $t1,$t2,$t3,1", "Add rk to rj shifted left by 1..4 bits, word result",
            "000000000000010 dd ccccc bbbbb aaaaa", new SimulationCode() {
               public void simulate(ProgramStatement statement) throws ProcessingException {
                  long[] o = statement.getOperands();
                  int sh = ((int)o[3] & 0x3);
                  int res = (((int)RegisterFile64.getValue((int)o[1])) << sh) + (int)RegisterFile64.getValue((int)o[2]);
                  RegisterFile64.updateRegister((int)o[0], res);
               }
            });
      add4R("alsl.wu $t1,$t2,$t3,1", "Add rk to rj shifted left by 1..4 bits, zero-extended word result",
            "000000000000011 dd ccccc bbbbb aaaaa", new SimulationCode() {
               public void simulate(ProgramStatement statement) throws ProcessingException {
                  long[] o = statement.getOperands();
                  int sh = ((int)o[3] & 0x3);
                  int res = (((int)RegisterFile64.getValue((int)o[1])) << sh) + (int)RegisterFile64.getValue((int)o[2]);
                  RegisterFile64.updateRegister((int)o[0], res & 0xFFFFFFFFL);
               }
            });
      add4R("alsl.d $t1,$t2,$t3,1", "Add rk to rj shifted left by 1..4 bits, doubleword result",
            "000000000010110 dd ccccc bbbbb aaaaa", new SimulationCode() {
               public void simulate(ProgramStatement statement) throws ProcessingException {
                  long[] o = statement.getOperands();
                  int sh = ((int)o[3] & 0x3);
                  RegisterFile64.updateRegister((int)o[0], (RegisterFile64.getValue((int)o[1]) << sh) + RegisterFile64.getValue((int)o[2]));
               }
            });

      addI20("pcaddi $t1,-100000", "Add sign-extended si20<<2 to PC",
            "0001100 bbbbbbbbbbbbbbbbbbbb aaaaa", 2, false);
      addI20("pcalau12i $t1,-100000", "Add sign-extended si20<<12 to PC and clear low 12 bits",
            "0001101 bbbbbbbbbbbbbbbbbbbb aaaaa", 12, true);
      addI20("pcaddu18i $t1,-100000", "Add sign-extended si20<<18 to PC",
            "0001111 bbbbbbbbbbbbbbbbbbbb aaaaa", 18, false);

      add3R("maskeqz $t1,$t2,$t3", "Write zero if rk is zero, otherwise rj",
            "00000000000100110 ccccc bbbbb aaaaa", new SimulationCode() {
               public void simulate(ProgramStatement statement) throws ProcessingException {
                  long[] o = statement.getOperands();
                  RegisterFile64.updateRegister((int)o[0], RegisterFile64.getValue((int)o[2]) == 0 ? 0 : RegisterFile64.getValue((int)o[1]));
               }
            });
      add3R("masknez $t1,$t2,$t3", "Write zero if rk is nonzero, otherwise rj",
            "00000000000100111 ccccc bbbbb aaaaa", new SimulationCode() {
               public void simulate(ProgramStatement statement) throws ProcessingException {
                  long[] o = statement.getOperands();
                  RegisterFile64.updateRegister((int)o[0], RegisterFile64.getValue((int)o[2]) != 0 ? 0 : RegisterFile64.getValue((int)o[1]));
               }
            });
      add3R("orn $t1,$t2,$t3", "Bitwise OR with inverted rk",
            "00000000000101100 ccccc bbbbb aaaaa", bitwise3(0));
      add3R("andn $t1,$t2,$t3", "Bitwise AND with inverted rk",
            "00000000000101101 ccccc bbbbb aaaaa", bitwise3(1));

      add3R("mulw.d.w $t1,$t2,$t3", "Signed 32-bit multiply with 64-bit result",
            "00000000000111110 ccccc bbbbb aaaaa", new SimulationCode() {
               public void simulate(ProgramStatement statement) throws ProcessingException {
                  long[] o = statement.getOperands();
                  RegisterFile64.updateRegister((int)o[0], (long)(int)RegisterFile64.getValue((int)o[1]) * (long)(int)RegisterFile64.getValue((int)o[2]));
               }
            });
      add3R("mulw.d.wu $t1,$t2,$t3", "Unsigned 32-bit multiply with 64-bit result",
            "00000000000111111 ccccc bbbbb aaaaa", new SimulationCode() {
               public void simulate(ProgramStatement statement) throws ProcessingException {
                  long[] o = statement.getOperands();
                  RegisterFile64.updateRegister((int)o[0], (RegisterFile64.getValue((int)o[1]) & 0xFFFFFFFFL) * (RegisterFile64.getValue((int)o[2]) & 0xFFFFFFFFL));
               }
            });

      add3R("rotr.w $t1,$t2,$t3", "Rotate word right by rk[4:0]",
            "00000000000110110 ccccc bbbbb aaaaa", rotate(false));
      add3R("rotr.d $t1,$t2,$t3", "Rotate doubleword right by rk[5:0]",
            "00000000000110111 ccccc bbbbb aaaaa", rotate(true));
      addShiftImm("rotri.w $t1,$t2,10", "Rotate word right by ui5",
            "00000000010011001 ccccc bbbbb aaaaa", false, true);
      addShiftImm("rotri.d $t1,$t2,32", "Rotate doubleword right by ui6",
            "00000000010011011 ccccc bbbbb aaaaa", true, true);

      add2R("ext.w.b $t1,$t2", "Sign-extend byte to GR width",
            "0000000000000000010111 bbbbb aaaaa", ext(8));
      add2R("ext.w.h $t1,$t2", "Sign-extend halfword to GR width",
            "0000000000000000010110 bbbbb aaaaa", ext(16));
      addCountOps();
      addByteAndBitOps();
      addBstrOps();
      addZeroBranchOps();
      addIndexedMemoryOps();
      addBoundCheckedMemoryOps();
      addPointerAndBarrierOps();
      addLlScOps();
      addAtomicMemoryOps();
      addCrcOps();
      addTimeAndConfigOps();
   }

   public BasicInstruction findByBinaryCode(int binaryInstr) {
      ArrayList matchMaps = this.opcodeMatchMaps;
      for (int i = 0; i < matchMaps.size(); i++) {
         MatchMap map = (MatchMap) matchMaps.get(i);
         BasicInstruction ret = map.find(binaryInstr);
         if (ret != null)
            return ret;
      }
      return null;
   }

   private void add3R(String example, String description, String mask, SimulationCode code) {
      instructionList.add(new BasicInstruction(example, description, BasicInstructionFormat.THREE_R_TYPE, mask, code));
   }

   private void add4R(String example, String description, String mask, SimulationCode code) {
      instructionList.add(new BasicInstruction(example, description, BasicInstructionFormat.FOUR_R_TYPE, mask, code));
   }

   private void add2R(String example, String description, String mask, SimulationCode code) {
      instructionList.add(new BasicInstruction(example, description, BasicInstructionFormat.TWO_R_TYPE, mask, code));
   }

   private void addRI(String example, String description, String mask, SimulationCode code) {
      instructionList.add(new BasicInstruction(example, description, BasicInstructionFormat.TWO_R_I16_TYPE, mask, code));
   }

   private void addI20(String example, String description, String mask, final int shift, final boolean clearLow12) {
      instructionList.add(new BasicInstruction(example, description, BasicInstructionFormat.ONE_R_I20_TYPE, mask,
            new SimulationCode() {
               public void simulate(ProgramStatement statement) throws ProcessingException {
                  long[] o = statement.getOperands();
                  long value = RegisterFile64.getProgramCounter() + (signExtend(o[1], 20) << shift);
                  RegisterFile64.updateRegister((int)o[0], clearLow12 ? (value & ~0xFFFL) : value);
               }
            }));
   }

   private static long signExtend(long value, int bits) {
      long shift = 64 - bits;
      return (value << shift) >> shift;
   }

   private static long maskBits(int bits) {
      return bits == 64 ? -1L : ((1L << bits) - 1);
   }

   private static long pickBits(long value, int high, int low) {
      return (value >>> low) & maskBits(high - low + 1);
   }

   private SimulationCode bitwise3(final int op) {
      return new SimulationCode() {
         public void simulate(ProgramStatement statement) throws ProcessingException {
            long[] o = statement.getOperands();
            long rj = RegisterFile64.getValue((int)o[1]);
            long rk = RegisterFile64.getValue((int)o[2]);
            RegisterFile64.updateRegister((int)o[0], op == 0 ? (rj | ~rk) : (rj & ~rk));
         }
      };
   }

   private SimulationCode ext(final int bits) {
      return new SimulationCode() {
         public void simulate(ProgramStatement statement) throws ProcessingException {
            long[] o = statement.getOperands();
            RegisterFile64.updateRegister((int)o[0], signExtend(RegisterFile64.getValue((int)o[1]), bits));
         }
      };
   }

   private SimulationCode rotate(final boolean doubleword) {
      return new SimulationCode() {
         public void simulate(ProgramStatement statement) throws ProcessingException {
            long[] o = statement.getOperands();
            int sh = (int)(RegisterFile64.getValue((int)o[2]) & (doubleword ? 0x3F : 0x1F));
            if (doubleword) {
               RegisterFile64.updateRegister((int)o[0], Long.rotateRight(RegisterFile64.getValue((int)o[1]), sh));
            } else {
               RegisterFile64.updateRegister((int)o[0], Integer.rotateRight((int)RegisterFile64.getValue((int)o[1]), sh));
            }
         }
      };
   }

   private void addShiftImm(String example, String description, String mask, final boolean doubleword, final boolean rotate) {
      add3R(example, description, mask, new SimulationCode() {
         public void simulate(ProgramStatement statement) throws ProcessingException {
            long[] o = statement.getOperands();
            int sh = (int)o[2] & (doubleword ? 0x3F : 0x1F);
            if (rotate) {
               if (doubleword) RegisterFile64.updateRegister((int)o[0], Long.rotateRight(RegisterFile64.getValue((int)o[1]), sh));
               else RegisterFile64.updateRegister((int)o[0], Integer.rotateRight((int)RegisterFile64.getValue((int)o[1]), sh));
            }
         }
      });
   }

   private void addCountOps() {
      add2R("clo.w $t1,$t2", "Count leading ones in word", "0000000000000000000100 bbbbb aaaaa", count(0, false));
      add2R("clz.w $t1,$t2", "Count leading zeros in word", "0000000000000000000101 bbbbb aaaaa", count(1, false));
      add2R("cto.w $t1,$t2", "Count trailing ones in word", "0000000000000000000110 bbbbb aaaaa", count(2, false));
      add2R("ctz.w $t1,$t2", "Count trailing zeros in word", "0000000000000000000111 bbbbb aaaaa", count(3, false));
      add2R("clo.d $t1,$t2", "Count leading ones in doubleword", "0000000000000000001000 bbbbb aaaaa", count(0, true));
      add2R("clz.d $t1,$t2", "Count leading zeros in doubleword", "0000000000000000001001 bbbbb aaaaa", count(1, true));
      add2R("cto.d $t1,$t2", "Count trailing ones in doubleword", "0000000000000000001010 bbbbb aaaaa", count(2, true));
      add2R("ctz.d $t1,$t2", "Count trailing zeros in doubleword", "0000000000000000001011 bbbbb aaaaa", count(3, true));
   }

   private SimulationCode count(final int op, final boolean doubleword) {
      return new SimulationCode() {
         public void simulate(ProgramStatement statement) throws ProcessingException {
            long[] o = statement.getOperands();
            long v = RegisterFile64.getValue((int)o[1]);
            int result;
            if (doubleword) {
               if (op == 0) result = Long.numberOfLeadingZeros(~v);
               else if (op == 1) result = Long.numberOfLeadingZeros(v);
               else if (op == 2) result = Long.numberOfTrailingZeros(~v);
               else result = Long.numberOfTrailingZeros(v);
            } else {
               int w = (int)v;
               if (op == 0) result = Integer.numberOfLeadingZeros(~w);
               else if (op == 1) result = Integer.numberOfLeadingZeros(w);
               else if (op == 2) result = Integer.numberOfTrailingZeros(~w);
               else result = Integer.numberOfTrailingZeros(w);
            }
            RegisterFile64.updateRegister((int)o[0], result);
         }
      };
   }

   private void addByteAndBitOps() {
      add4R("bytepick.w $t1,$t2,$t3,1", "Pick 4 bytes from concatenated rk:rj word", "000000000000100 dd ccccc bbbbb aaaaa", bytepick(false));
      add4R("bytepick.d $t1,$t2,$t3,1", "Pick 8 bytes from concatenated rk:rj doubleword", "00000000000011 ddd ccccc bbbbb aaaaa", bytepick(true));
      add2R("revb.2h $t1,$t2", "Reverse bytes within two halfwords", "0000000000000000001100 bbbbb aaaaa", unaryBitOp(0));
      add2R("revb.4h $t1,$t2", "Reverse bytes within four halfwords", "0000000000000000001101 bbbbb aaaaa", unaryBitOp(1));
      add2R("revb.2w $t1,$t2", "Reverse bytes within two words", "0000000000000000001110 bbbbb aaaaa", unaryBitOp(2));
      add2R("revb.d $t1,$t2", "Reverse all bytes in doubleword", "0000000000000000001111 bbbbb aaaaa", unaryBitOp(3));
      add2R("revh.2w $t1,$t2", "Reverse halfwords within two words", "0000000000000000011100 bbbbb aaaaa", unaryBitOp(4));
      add2R("revh.d $t1,$t2", "Reverse halfwords in doubleword", "0000000000000000011101 bbbbb aaaaa", unaryBitOp(5));
      add2R("bitrev.4b $t1,$t2", "Reverse bits in each byte of low word", "0000000000000000011110 bbbbb aaaaa", unaryBitOp(6));
      add2R("bitrev.8b $t1,$t2", "Reverse bits in each byte of doubleword", "0000000000000000011111 bbbbb aaaaa", unaryBitOp(7));
      add2R("bitrev.w $t1,$t2", "Reverse bits in word", "0000000000000000100000 bbbbb aaaaa", unaryBitOp(8));
      add2R("bitrev.d $t1,$t2", "Reverse bits in doubleword", "0000000000000000100001 bbbbb aaaaa", unaryBitOp(9));
   }

   private SimulationCode bytepick(final boolean doubleword) {
      return new SimulationCode() {
         public void simulate(ProgramStatement statement) throws ProcessingException {
            long[] o = statement.getOperands();
            int sa = (int)o[3] & (doubleword ? 7 : 3);
            if (doubleword) {
               long rj = RegisterFile64.getValue((int)o[1]);
               long rk = RegisterFile64.getValue((int)o[2]);
               long result = sa == 0 ? rj : (rj >>> (sa * 8)) | (rk << ((8 - sa) * 8));
               RegisterFile64.updateRegister((int)o[0], result);
            } else {
               long rj = RegisterFile64.getValue((int)o[1]) & 0xFFFFFFFFL;
               long rk = RegisterFile64.getValue((int)o[2]) & 0xFFFFFFFFL;
               long result = ((rj | (rk << 32)) >>> (sa * 8)) & 0xFFFFFFFFL;
               RegisterFile64.updateRegister((int)o[0], (int)result);
            }
         }
      };
   }

   private SimulationCode unaryBitOp(final int op) {
      return new SimulationCode() {
         public void simulate(ProgramStatement statement) throws ProcessingException {
            long[] o = statement.getOperands();
            long v = RegisterFile64.getValue((int)o[1]);
            long r = v;
            if (op == 0) r = signExtend(reverseBytesInHalfwords((int)v, 2), 32);
            else if (op == 1) r = reverseBytesInHalfwords(v, 4);
            else if (op == 2) r = (Integer.toUnsignedLong(Integer.reverseBytes((int)v)) | ((long)Integer.reverseBytes((int)(v >>> 32)) << 32));
            else if (op == 3) r = Long.reverseBytes(v);
            else if (op == 4) r = reverseHalfwordsInWords(v);
            else if (op == 5) r = reverseHalfwords(v);
            else if (op == 6) r = signExtend(reverseBitsEachByte((int)v, 4), 32);
            else if (op == 7) r = reverseBitsEachByte(v, 8);
            else if (op == 8) r = Integer.reverse((int)v);
            else if (op == 9) r = Long.reverse(v);
            RegisterFile64.updateRegister((int)o[0], r);
         }
      };
   }

   private static long reverseBytesInHalfwords(long value, int halfwords) {
      long r = 0;
      for (int i = 0; i < halfwords; i++) {
         long h = (value >>> (i * 16)) & 0xFFFFL;
         r |= (((h & 0xFF) << 8) | ((h >>> 8) & 0xFF)) << (i * 16);
      }
      return r;
   }

   private static long reverseHalfwordsInWords(long value) {
      long low = ((value & 0xFFFFL) << 16) | ((value >>> 16) & 0xFFFFL);
      long high = (((value >>> 32) & 0xFFFFL) << 16) | ((value >>> 48) & 0xFFFFL);
      return low | (high << 32);
   }

   private static long reverseHalfwords(long value) {
      return ((value & 0xFFFFL) << 48) | (((value >>> 16) & 0xFFFFL) << 32)
            | (((value >>> 32) & 0xFFFFL) << 16) | ((value >>> 48) & 0xFFFFL);
   }

   private static long reverseBitsEachByte(long value, int bytes) {
      long r = 0;
      for (int i = 0; i < bytes; i++) {
         int b = (int)((value >>> (i * 8)) & 0xFF);
         r |= (long)(Integer.reverse(b) >>> 24) << (i * 8);
      }
      return r;
   }

   private void addBstrOps() {
      add4R("bstrins.w $t1,$t2,10,2", "Insert bit field into word", "00000000011 ccccc 0 ddddd bbbbb aaaaa", bstr(true, false));
      add4R("bstrpick.w $t1,$t2,10,2", "Pick bit field from word", "00000000011 ccccc 1 ddddd bbbbb aaaaa", bstr(false, false));
      add4R("bstrins.d $t1,$t2,32,2", "Insert bit field into doubleword", "0000000010 cccccc dddddd bbbbb aaaaa", bstr(true, true));
      add4R("bstrpick.d $t1,$t2,32,2", "Pick bit field from doubleword", "0000000011 cccccc dddddd bbbbb aaaaa", bstr(false, true));
   }

   private SimulationCode bstr(final boolean insert, final boolean doubleword) {
      return new SimulationCode() {
         public void simulate(ProgramStatement statement) throws ProcessingException {
            long[] o = statement.getOperands();
            int msb = (int)o[2];
            int lsb = (int)o[3];
            int width = msb - lsb + 1;
            long fieldMask = maskBits(width) << lsb;
            if (insert) {
               long rd = RegisterFile64.getValue((int)o[0]);
               long rj = RegisterFile64.getValue((int)o[1]);
               long res = (rd & ~fieldMask) | ((rj << lsb) & fieldMask);
               RegisterFile64.updateRegister((int)o[0], doubleword ? res : (int)res);
            } else {
               long res = pickBits(RegisterFile64.getValue((int)o[1]), msb, lsb);
               RegisterFile64.updateRegister((int)o[0], doubleword ? res : (int)res);
            }
         }
      };
   }

   private void addZeroBranchOps() {
      instructionList.add(new BasicInstruction("beqz $t1,label", "Branch if rj is zero",
            BasicInstructionFormat.ONE_R_I21_TYPE, "010000 bbbbbbbbbbbbbbbb aaaaa ccccc",
            new SimulationCode() {
               public void simulate(ProgramStatement statement) throws ProcessingException {
                  long[] o = statement.getOperands();
                  if (RegisterFile64.getValue((int)o[0]) == 0) processBranch((int)o[1]);
               }
            }));
      instructionList.add(new BasicInstruction("bnez $t1,label", "Branch if rj is nonzero",
            BasicInstructionFormat.ONE_R_I21_TYPE, "010001 bbbbbbbbbbbbbbbb aaaaa ccccc",
            new SimulationCode() {
               public void simulate(ProgramStatement statement) throws ProcessingException {
                  long[] o = statement.getOperands();
                  if (RegisterFile64.getValue((int)o[0]) != 0) processBranch((int)o[1]);
               }
            }));
   }

   private void addIndexedMemoryOps() {
      add3R("ldx.b $t1,$t2,$t3", "Load signed byte from rj+rk", "00111000000000000 ccccc bbbbb aaaaa", loadIndexed(1, true));
      add3R("ldx.h $t1,$t2,$t3", "Load signed halfword from rj+rk", "00111000000001000 ccccc bbbbb aaaaa", loadIndexed(2, true));
      add3R("ldx.w $t1,$t2,$t3", "Load signed word from rj+rk", "00111000000010000 ccccc bbbbb aaaaa", loadIndexed(4, true));
      add3R("ldx.d $t1,$t2,$t3", "Load doubleword from rj+rk", "00111000000011000 ccccc bbbbb aaaaa", loadIndexed(8, true));
      add3R("stx.b $t1,$t2,$t3", "Store byte to rj+rk", "00111000000100000 ccccc bbbbb aaaaa", storeIndexed(1));
      add3R("stx.h $t1,$t2,$t3", "Store halfword to rj+rk", "00111000000101000 ccccc bbbbb aaaaa", storeIndexed(2));
      add3R("stx.w $t1,$t2,$t3", "Store word to rj+rk", "00111000000110000 ccccc bbbbb aaaaa", storeIndexed(4));
      add3R("stx.d $t1,$t2,$t3", "Store doubleword to rj+rk", "00111000000111000 ccccc bbbbb aaaaa", storeIndexed(8));
      add3R("ldx.bu $t1,$t2,$t3", "Load unsigned byte from rj+rk", "00111000001000000 ccccc bbbbb aaaaa", loadIndexed(1, false));
      add3R("ldx.hu $t1,$t2,$t3", "Load unsigned halfword from rj+rk", "00111000001001000 ccccc bbbbb aaaaa", loadIndexed(2, false));
      add3R("ldx.wu $t1,$t2,$t3", "Load unsigned word from rj+rk", "00111000001010000 ccccc bbbbb aaaaa", loadIndexed(4, false));
      add3R("preldx 0,$t2,$t3", "Prefetch indexed address; modeled as no-op", "00111000001011000 ccccc bbbbb aaaaa", nop());
      instructionList.add(new BasicInstruction("ld.wu $t1,$t2,-1000", "Load unsigned word",
            BasicInstructionFormat.TWO_R_I12_TYPE, "0010101010 cccccccccccc bbbbb aaaaa", loadImmediate(4, false)));
      instructionList.add(new BasicInstruction("preld 0,$t2,-1000", "Prefetch address; modeled as no-op",
            BasicInstructionFormat.TWO_R_I12_TYPE, "0010101011 cccccccccccc bbbbb aaaaa", nop()));
   }

   private SimulationCode loadIndexed(final int bytes, final boolean signed) {
      return new SimulationCode() {
         public void simulate(ProgramStatement statement) throws ProcessingException {
            long[] o = statement.getOperands();
            loadToRegister(statement, (int)o[0], RegisterFile64.getValue((int)o[1]) + RegisterFile64.getValue((int)o[2]), bytes, signed);
         }
      };
   }

   private SimulationCode loadImmediate(final int bytes, final boolean signed) {
      return new SimulationCode() {
         public void simulate(ProgramStatement statement) throws ProcessingException {
            long[] o = statement.getOperands();
            loadToRegister(statement, (int)o[0], RegisterFile64.getValue((int)o[1]) + signExtend(o[2], 12), bytes, signed);
         }
      };
   }

   private SimulationCode storeIndexed(final int bytes) {
      return new SimulationCode() {
         public void simulate(ProgramStatement statement) throws ProcessingException {
            long[] o = statement.getOperands();
            storeFromRegister(statement, (int)o[0], RegisterFile64.getValue((int)o[1]) + RegisterFile64.getValue((int)o[2]), bytes);
         }
      };
   }

   private void addBoundCheckedMemoryOps() {
      add3R("ldgt.b $t1,$t2,$t3", "Load signed byte if rj > rk", "00111000011110000 ccccc bbbbb aaaaa", boundLoad(1, true));
      add3R("ldgt.h $t1,$t2,$t3", "Load signed halfword if rj > rk", "00111000011110001 ccccc bbbbb aaaaa", boundLoad(2, true));
      add3R("ldgt.w $t1,$t2,$t3", "Load signed word if rj > rk", "00111000011110010 ccccc bbbbb aaaaa", boundLoad(4, true));
      add3R("ldgt.d $t1,$t2,$t3", "Load doubleword if rj > rk", "00111000011110011 ccccc bbbbb aaaaa", boundLoad(8, true));
      add3R("ldle.b $t1,$t2,$t3", "Load signed byte if rj <= rk", "00111000011110100 ccccc bbbbb aaaaa", boundLoad(1, false));
      add3R("ldle.h $t1,$t2,$t3", "Load signed halfword if rj <= rk", "00111000011110101 ccccc bbbbb aaaaa", boundLoad(2, false));
      add3R("ldle.w $t1,$t2,$t3", "Load signed word if rj <= rk", "00111000011110110 ccccc bbbbb aaaaa", boundLoad(4, false));
      add3R("ldle.d $t1,$t2,$t3", "Load doubleword if rj <= rk", "00111000011110111 ccccc bbbbb aaaaa", boundLoad(8, false));
      add3R("stgt.b $t1,$t2,$t3", "Store byte if rj > rk", "00111000011111000 ccccc bbbbb aaaaa", boundStore(1, true));
      add3R("stgt.h $t1,$t2,$t3", "Store halfword if rj > rk", "00111000011111001 ccccc bbbbb aaaaa", boundStore(2, true));
      add3R("stgt.w $t1,$t2,$t3", "Store word if rj > rk", "00111000011111010 ccccc bbbbb aaaaa", boundStore(4, true));
      add3R("stgt.d $t1,$t2,$t3", "Store doubleword if rj > rk", "00111000011111011 ccccc bbbbb aaaaa", boundStore(8, true));
      add3R("stle.b $t1,$t2,$t3", "Store byte if rj <= rk", "00111000011111100 ccccc bbbbb aaaaa", boundStore(1, false));
      add3R("stle.h $t1,$t2,$t3", "Store halfword if rj <= rk", "00111000011111101 ccccc bbbbb aaaaa", boundStore(2, false));
      add3R("stle.w $t1,$t2,$t3", "Store word if rj <= rk", "00111000011111110 ccccc bbbbb aaaaa", boundStore(4, false));
      add3R("stle.d $t1,$t2,$t3", "Store doubleword if rj <= rk", "00111000011111111 ccccc bbbbb aaaaa", boundStore(8, false));
   }

   private SimulationCode boundLoad(final int bytes, final boolean greaterThan) {
      return new SimulationCode() {
         public void simulate(ProgramStatement statement) throws ProcessingException {
            long[] o = statement.getOperands();
            long address = RegisterFile64.getValue((int)o[1]);
            long bound = RegisterFile64.getValue((int)o[2]);
            if (greaterThan ? address <= bound : address > bound) {
               throw new ProcessingException(statement, "bound check failed");
            }
            loadToRegister(statement, (int)o[0], address, bytes, true);
         }
      };
   }

   private SimulationCode boundStore(final int bytes, final boolean greaterThan) {
      return new SimulationCode() {
         public void simulate(ProgramStatement statement) throws ProcessingException {
            long[] o = statement.getOperands();
            long address = RegisterFile64.getValue((int)o[1]);
            long bound = RegisterFile64.getValue((int)o[2]);
            if (greaterThan ? address <= bound : address > bound) {
               throw new ProcessingException(statement, "bound check failed");
            }
            storeFromRegister(statement, (int)o[0], address, bytes);
         }
      };
   }

   private void addPointerAndBarrierOps() {
      instructionList.add(new BasicInstruction("ldptr.w $t1,$t2,-1000", "Load signed word using si14<<2",
            BasicInstructionFormat.TWO_R_I14_TYPE, "00100100 cccccccccccccc bbbbb aaaaa", loadPointer(4, true)));
      instructionList.add(new BasicInstruction("stptr.w $t1,$t2,-1000", "Store word using si14<<2",
            BasicInstructionFormat.TWO_R_I14_TYPE, "00100101 cccccccccccccc bbbbb aaaaa", storePointer(4)));
      instructionList.add(new BasicInstruction("ldptr.d $t1,$t2,-1000", "Load doubleword using si14<<2",
            BasicInstructionFormat.TWO_R_I14_TYPE, "00100110 cccccccccccccc bbbbb aaaaa", loadPointer(8, true)));
      instructionList.add(new BasicInstruction("stptr.d $t1,$t2,-1000", "Store doubleword using si14<<2",
            BasicInstructionFormat.TWO_R_I14_TYPE, "00100111 cccccccccccccc bbbbb aaaaa", storePointer(8)));
      instructionList.add(new BasicInstruction("dbar 0", "Data barrier; modeled as no-op",
            BasicInstructionFormat.SYSCALL, "00111000011100100 aaaaaaaaaaaaaaa", nop()));
      instructionList.add(new BasicInstruction("ibar 0", "Instruction barrier; modeled as no-op",
            BasicInstructionFormat.SYSCALL, "00111000011100101 aaaaaaaaaaaaaaa", nop()));
   }

   private SimulationCode loadPointer(final int bytes, final boolean signed) {
      return new SimulationCode() {
         public void simulate(ProgramStatement statement) throws ProcessingException {
            long[] o = statement.getOperands();
            loadToRegister(statement, (int)o[0], RegisterFile64.getValue((int)o[1]) + (signExtend(o[2], 14) << 2), bytes, signed);
         }
      };
   }

   private SimulationCode storePointer(final int bytes) {
      return new SimulationCode() {
         public void simulate(ProgramStatement statement) throws ProcessingException {
            long[] o = statement.getOperands();
            storeFromRegister(statement, (int)o[0], RegisterFile64.getValue((int)o[1]) + (signExtend(o[2], 14) << 2), bytes);
         }
      };
   }

   private void addLlScOps() {
      instructionList.add(new BasicInstruction("ll.w $t1,$t2,-1000", "Load linked word",
            BasicInstructionFormat.TWO_R_I14_TYPE, "00100000 cccccccccccccc bbbbb aaaaa", ll(4)));
      instructionList.add(new BasicInstruction("sc.w $t1,$t2,-1000", "Store conditional word",
            BasicInstructionFormat.TWO_R_I14_TYPE, "00100001 cccccccccccccc bbbbb aaaaa", sc(4)));
      instructionList.add(new BasicInstruction("ll.d $t1,$t2,-1000", "Load linked doubleword",
            BasicInstructionFormat.TWO_R_I14_TYPE, "00100010 cccccccccccccc bbbbb aaaaa", ll(8)));
      instructionList.add(new BasicInstruction("sc.d $t1,$t2,-1000", "Store conditional doubleword",
            BasicInstructionFormat.TWO_R_I14_TYPE, "00100011 cccccccccccccc bbbbb aaaaa", sc(8)));
   }

   private SimulationCode ll(final int bytes) {
      return new SimulationCode() {
         public void simulate(ProgramStatement statement) throws ProcessingException {
            long[] o = statement.getOperands();
            long address = RegisterFile64.getValue((int)o[1]) + (signExtend(o[2], 14) << 2);
            loadToRegister(statement, (int)o[0], address, bytes, true);
            llBit = true;
            llAddress = address;
         }
      };
   }

   private SimulationCode sc(final int bytes) {
      return new SimulationCode() {
         public void simulate(ProgramStatement statement) throws ProcessingException {
            long[] o = statement.getOperands();
            long address = RegisterFile64.getValue((int)o[1]) + (signExtend(o[2], 14) << 2);
            long value = RegisterFile64.getValue((int)o[0]);
            if (llBit && llAddress == address) {
               storeValue(statement, address, value, bytes);
               RegisterFile64.updateRegister((int)o[0], 1);
            } else {
               RegisterFile64.updateRegister((int)o[0], 0);
            }
            llBit = false;
         }
      };
   }

   private void addAtomicMemoryOps() {
      String[] ops = {"amswap", "amadd", "amand", "amor", "amxor", "ammax", "ammin", "ammax", "ammin"};
      int[] kinds = {0, 1, 2, 3, 4, 5, 6, 7, 8};
      int[] base = {
            Integer.parseInt("00111000011000000", 2),
            Integer.parseInt("00111000011000010", 2),
            Integer.parseInt("00111000011000100", 2),
            Integer.parseInt("00111000011000110", 2),
            Integer.parseInt("00111000011001000", 2),
            Integer.parseInt("00111000011001010", 2),
            Integer.parseInt("00111000011001100", 2),
            Integer.parseInt("00111000011001110", 2),
            Integer.parseInt("00111000011010000", 2)
      };
      for (int i = 0; i < ops.length; i++) {
         addAtomicPair(ops[i], kinds[i], base[i], false);
         addAtomicPair(ops[i] + "_db", kinds[i], base[i] + 0x12, true);
      }
      addAtomicSmall("amswap.b", 1, 0, "00111000010111000 ccccc bbbbb aaaaa");
      addAtomicSmall("amswap.h", 2, 0, "00111000010111001 ccccc bbbbb aaaaa");
      addAtomicSmall("amadd.b", 1, 1, "00111000010111010 ccccc bbbbb aaaaa");
      addAtomicSmall("amadd.h", 2, 1, "00111000010111011 ccccc bbbbb aaaaa");
      addAtomicSmall("amswap_db.b", 1, 0, "00111000010111100 ccccc bbbbb aaaaa");
      addAtomicSmall("amswap_db.h", 2, 0, "00111000010111101 ccccc bbbbb aaaaa");
      addAtomicSmall("amadd_db.b", 1, 1, "00111000010111110 ccccc bbbbb aaaaa");
      addAtomicSmall("amadd_db.h", 2, 1, "00111000010111111 ccccc bbbbb aaaaa");
      addAtomicCas();
   }

   private void addAtomicPair(String name, int kind, int opcodeBase, boolean db) {
      String opW = String.format("%17s", Integer.toBinaryString(opcodeBase)).replace(' ', '0');
      String opD = String.format("%17s", Integer.toBinaryString(opcodeBase + 1)).replace(' ', '0');
      String wu = (kind == 7 || kind == 8) ? "u" : "";
      String du = (kind == 7 || kind == 8) ? "u" : "";
      add3R(name + ".w" + wu + " $t1,$t2,$t3", "Atomic memory word operation", opW + " ccccc bbbbb aaaaa", atomic(4, kind));
      add3R(name + ".d" + du + " $t1,$t2,$t3", "Atomic memory doubleword operation", opD + " ccccc bbbbb aaaaa", atomic(8, kind));
   }

   private void addAtomicSmall(String name, int bytes, int kind, String mask) {
      add3R(name + " $t1,$t2,$t3", "Atomic byte/halfword operation", mask, atomic(bytes, kind));
   }

   private void addAtomicCas() {
      String[] suffix = {"b", "h", "w", "d", "db.b", "db.h", "db.w", "db.d"};
      int[] bytes = {1, 2, 4, 8, 1, 2, 4, 8};
      int start = Integer.parseInt("00111000010110000", 2);
      for (int i = 0; i < suffix.length; i++) {
         String op = String.format("%17s", Integer.toBinaryString(start + i)).replace(' ', '0');
         String mnemonic = suffix[i].startsWith("db.") ? "amcas_" + suffix[i] : "amcas." + suffix[i];
         add3R(mnemonic + " $t1,$t2,$t3", "Atomic compare and swap", op + " ccccc bbbbb aaaaa", atomicCas(bytes[i]));
      }
   }

   private SimulationCode atomic(final int bytes, final int kind) {
      return new SimulationCode() {
         public void simulate(ProgramStatement statement) throws ProcessingException {
            long[] o = statement.getOperands();
            long address = RegisterFile64.getValue((int)o[2]);
            long old = loadValue(statement, address, bytes);
            long rhs = RegisterFile64.getValue((int)o[1]);
            long next;
            if (kind == 0) next = rhs;
            else if (kind == 1) next = old + rhs;
            else if (kind == 2) next = old & rhs;
            else if (kind == 3) next = old | rhs;
            else if (kind == 4) next = old ^ rhs;
            else if (kind == 5) next = old >= rhs ? old : rhs;
            else if (kind == 6) next = old <= rhs ? old : rhs;
            else if (kind == 7) next = Long.compareUnsigned(old, rhs) >= 0 ? old : rhs;
            else next = Long.compareUnsigned(old, rhs) <= 0 ? old : rhs;
            storeValue(statement, address, next, bytes);
            RegisterFile64.updateRegister((int)o[0], bytes == 8 ? old : signExtend(old, bytes * 8));
         }
      };
   }

   private SimulationCode atomicCas(final int bytes) {
      return new SimulationCode() {
         public void simulate(ProgramStatement statement) throws ProcessingException {
            long[] o = statement.getOperands();
            long address = RegisterFile64.getValue((int)o[2]);
            long old = loadValue(statement, address, bytes);
            long expected = RegisterFile64.getValue((int)o[0]) & maskBits(bytes * 8);
            if ((old & maskBits(bytes * 8)) == expected) {
               storeValue(statement, address, RegisterFile64.getValue((int)o[1]), bytes);
            }
            RegisterFile64.updateRegister((int)o[0], bytes == 8 ? old : signExtend(old, bytes * 8));
         }
      };
   }

   private void addCrcOps() {
      addCrc("crc.w.b.w", 8, 0xEDB88320, "00000000001001000 ccccc bbbbb aaaaa");
      addCrc("crc.w.h.w", 16, 0xEDB88320, "00000000001001001 ccccc bbbbb aaaaa");
      addCrc("crc.w.w.w", 32, 0xEDB88320, "00000000001001010 ccccc bbbbb aaaaa");
      addCrc("crc.w.d.w", 64, 0xEDB88320, "00000000001001011 ccccc bbbbb aaaaa");
      addCrc("crcc.w.b.w", 8, 0x82F63B78, "00000000001001100 ccccc bbbbb aaaaa");
      addCrc("crcc.w.h.w", 16, 0x82F63B78, "00000000001001101 ccccc bbbbb aaaaa");
      addCrc("crcc.w.w.w", 32, 0x82F63B78, "00000000001001110 ccccc bbbbb aaaaa");
      addCrc("crcc.w.d.w", 64, 0x82F63B78, "00000000001001111 ccccc bbbbb aaaaa");
   }

   private void addCrc(String name, final int bits, final int poly, String mask) {
      add3R(name + " $t1,$t2,$t3", "CRC32 update", mask, new SimulationCode() {
         public void simulate(ProgramStatement statement) throws ProcessingException {
            long[] o = statement.getOperands();
            int crc = (int)RegisterFile64.getValue((int)o[2]);
            long data = RegisterFile64.getValue((int)o[1]);
            for (int i = 0; i < bits; i++) {
               int mix = (crc ^ (int)(data >>> i)) & 1;
               crc >>>= 1;
               if (mix != 0) crc ^= poly;
            }
            RegisterFile64.updateRegister((int)o[0], crc);
         }
      });
   }

   private long loadValue(ProgramStatement statement, long address, int bytes) throws ProcessingException {
      try {
         if (bytes == 1) return Memory.getInstance().getByte(address) & 0xFFL;
         if (bytes == 2) return Memory.getInstance().getHalf(address) & 0xFFFFL;
         if (bytes == 4) return Memory.getInstance().getWord(address) & 0xFFFFFFFFL;
         return Memory.getInstance().getD(address);
      } catch (AddressErrorException e) {
         throw new ProcessingException(statement, e);
      }
   }

   private void storeValue(ProgramStatement statement, long address, long value, int bytes) throws ProcessingException {
      try {
         if (bytes == 1) Memory.getInstance().setByte(address, (int)value);
         else if (bytes == 2) Memory.getInstance().setHalf(address, (int)value);
         else if (bytes == 4) Memory.getInstance().setWord(address, (int)value);
         else Memory.getInstance().setD(address, value);
      } catch (AddressErrorException e) {
         throw new ProcessingException(statement, e);
      }
   }

   private void addTimeAndConfigOps() {
      add2R("rdtimel.w $t1,$t2", "Read low 32 bits of timer", "0000000000000000011000 bbbbb aaaaa", readTimer(0));
      add2R("rdtimeh.w $t1,$t2", "Read high 32 bits of timer", "0000000000000000011001 bbbbb aaaaa", readTimer(1));
      add2R("rdtime.d $t1,$t2", "Read 64-bit timer", "0000000000000000011010 bbbbb aaaaa", readTimer(2));
      add2R("cpucfg $t1,$t2", "Read CPU configuration word; unsupported words return zero",
            "0000000000000000011011 bbbbb aaaaa", new SimulationCode() {
               public void simulate(ProgramStatement statement) throws ProcessingException {
                  long[] o = statement.getOperands();
                  RegisterFile64.updateRegister((int)o[0], 0);
               }
            });
   }

   private SimulationCode readTimer(final int part) {
      return new SimulationCode() {
         public void simulate(ProgramStatement statement) throws ProcessingException {
            long[] o = statement.getOperands();
            long now = System.nanoTime();
            if (part == 0) RegisterFile64.updateRegister((int)o[0], (int)now);
            else if (part == 1) RegisterFile64.updateRegister((int)o[0], (int)(now >>> 32));
            else RegisterFile64.updateRegister((int)o[0], now);
            RegisterFile64.updateRegister((int)o[1], 0);
         }
      };
   }

   private SimulationCode nop() {
      return new SimulationCode() {
         public void simulate(ProgramStatement statement) throws ProcessingException { }
      };
   }

   private void loadToRegister(ProgramStatement statement, int rd, long address, int bytes, boolean signed) throws ProcessingException {
      try {
         long value;
         if (bytes == 1) value = Memory.getInstance().getByte(address) & 0xFFL;
         else if (bytes == 2) value = Memory.getInstance().getHalf(address) & 0xFFFFL;
         else if (bytes == 4) value = Memory.getInstance().getWord(address) & 0xFFFFFFFFL;
         else value = Memory.getInstance().getD(address);
         if (signed && bytes < 8) value = signExtend(value, bytes * 8);
         RegisterFile64.updateRegister(rd, value);
      } catch (AddressErrorException e) {
         throw new ProcessingException(statement, e);
      }
   }

   private void storeFromRegister(ProgramStatement statement, int rd, long address, int bytes) throws ProcessingException {
      try {
         long value = RegisterFile64.getValue(rd);
         if (bytes == 1) Memory.getInstance().setByte(address, (int)value);
         else if (bytes == 2) Memory.getInstance().setHalf(address, (int)value);
         else if (bytes == 4) Memory.getInstance().setWord(address, (int)value);
         else Memory.getInstance().setD(address, value);
      } catch (AddressErrorException e) {
         throw new ProcessingException(statement, e);
      }
   }

   /*
    * METHOD TO ADD PSEUDO-INSTRUCTIONS
    */

   private void addPseudoInstructions() {
      InputStream is = null;
      BufferedReader in = null;
      try {
         // leading "/" prevents package name being prepended to filepath.
         is = this.getClass().getResourceAsStream("/PseudoOps.txt");
         in = new BufferedReader(new InputStreamReader(is));
      } catch (NullPointerException e) {
         System.out.println(
               "Error: LoongArch pseudo-instruction file PseudoOps.txt not found.");
         System.exit(0);
      }
      try {
         String line, pseudoOp, template, firstTemplate, token;
         String description;
         StringTokenizer tokenizer;
         while ((line = in.readLine()) != null) {
            // skip over: comment lines, empty lines, lines starting with blank.
            if (!line.startsWith("#") && !line.startsWith(" ")
                  && line.length() > 0) {
               description = "";
               tokenizer = new StringTokenizer(line, "\t");
               pseudoOp = tokenizer.nextToken();
               template = "";
               firstTemplate = null;
               while (tokenizer.hasMoreTokens()) {
                  token = tokenizer.nextToken();
                  if (token.startsWith("#")) {
                     // Optional description must be last token in the line.
                     description = token.substring(1);
                     break;
                  }
                  if (token.startsWith("COMPACT")) {
                     // has second template for Compact (16-bit) memory config -- added DPS 3 Aug
                     // 2009
                     firstTemplate = template;
                     template = "";
                     continue;
                  }
                  template = template + token;
                  if (tokenizer.hasMoreTokens()) {
                     template = template + "\n";
                  }
               }
               ExtendedInstruction inst = (firstTemplate == null)
                     ? new ExtendedInstruction(pseudoOp, template, description)
                     : new ExtendedInstruction(pseudoOp, firstTemplate, template, description);
               instructionList.add(inst);
               // if (firstTemplate != null) System.out.println("\npseudoOp:
               // "+pseudoOp+"\ndefault template:\n"+firstTemplate+"\ncompact
               // template:\n"+template);
            }
         }
         in.close();
      } catch (IOException ioe) {
         System.out.println(
               "Internal Error: LoongArch pseudo-instructions could not be loaded.");
         System.exit(0);
      } catch (Exception ioe) {
         System.out.println(
               "Error: Invalid LoongArch pseudo-instruction specification.");
         System.exit(0);
      }

   }

   /**
    * Given an operator mnemonic, will return the corresponding Instruction
    * object(s)
    * from the instruction set. Uses straight linear search technique.
    *
    * @param name operator mnemonic (e.g. addi, sw,...)
    * @return list of corresponding Instruction object(s), or null if not found.
    */
   public ArrayList matchOperator(String name) {
      ArrayList matchingInstructions = null;
      // Linear search for now....
      for (int i = 0; i < instructionList.size(); i++) {
         if (((Instruction) instructionList.get(i)).getName().equalsIgnoreCase(name)) {
            if (matchingInstructions == null)
               matchingInstructions = new ArrayList();
            matchingInstructions.add(instructionList.get(i));
         }
      }
      return matchingInstructions;
   }

   /**
    * Given a string, will return the Instruction object(s) from the instruction
    * set whose operator mnemonic prefix matches it. Case-insensitive. For example
    * "s" will match "sw", "sh", "sb", etc. Uses straight linear search technique.
    *
    * @param name a string
    * @return list of matching Instruction object(s), or null if none match.
    */
   public ArrayList prefixMatchOperator(String name) {
      ArrayList matchingInstructions = null;
      // Linear search for now....
      if (name != null) {
         for (int i = 0; i < instructionList.size(); i++) {
            if (((Instruction) instructionList.get(i)).getName().toLowerCase().startsWith(name.toLowerCase())) {
               if (matchingInstructions == null)
                  matchingInstructions = new ArrayList();
               matchingInstructions.add(instructionList.get(i));
            }
         }
      }
      return matchingInstructions;
   }

   /*
    * Method to find and invoke a syscall given its service number. Each syscall
    * function is represented by an object in an array list. Each object is of
    * a class that implements Syscall or extends AbstractSyscall.
    */

   private void findAndSimulateSyscall(int number, ProgramStatement statement)
         throws ProcessingException {
      Syscall service = syscallLoader.findSyscall(number);
/*      if (Globals.debug) {
         System.out.println(service.getName() + "  begin:");
      }*/

      if (service != null) {

         service.simulate(statement);
         return;
      }
      throw new ProcessingException(statement,
            "invalid or unimplemented syscall service: " +
                  number + " ",
            Exceptions.SYSCALL_EXCEPTION);
   }

   /*
    * Method to process a successful branch condition. DO NOT USE WITH JUMP
    * INSTRUCTIONS! The branch operand is a relative displacement in words
    * whereas the jump operand is an absolute address in bytes.
    *
    * The parameter is displacement operand from instruction.
    *
    * Handles delayed branching if that setting is enabled.
    */
   // 4 January 2008 DPS: The subtraction of 4 bytes (instruction length) after
   // the shift has been removed. It is left in as commented-out code below.
   // This has the effect of always branching as if delayed branching is enabled,
   // even if it isn't. This mod must work in conjunction with
   // ProgramStatement.java, buildBasicStatementFromBasicInstruction() method near
   // the bottom (currently line 194, heavily commented).

   // @SuppressWarnings("deprecation")
   private void processBranch(int displacement) {
      // if (Globals.getSettings().getDelayedBranchingEnabled()) {
      // Register the branch target address (absolute byte address).
      // DelayedBranch.register(RegisterFile64.getProgramCounter() + (displacement <<
      // 2));
      // } else {
      // Decrement needed because PC has already been incremented
      RegisterFile64.setProgramCounter(
            RegisterFile64.getProgramCounter()
                  + (displacement << 2)); // - Instruction.INSTRUCTION_LENGTH);
      // }
   }

   /*
    * Method to process a jump. DO NOT USE WITH BRANCH INSTRUCTIONS!
    * The branch operand is a relative displacement in words
    * whereas the jump operand is an absolute address in bytes.
    *
    * The parameter is jump target absolute byte address.
    *
    * Handles delayed branching if that setting is enabled.
    */

   private void processJump(int targetAddress) {
      // if (Globals.getSettings().getDelayedBranchingEnabled()) {
      // DelayedBranch.register(targetAddress);
      // } else {
      RegisterFile64.setProgramCounter(targetAddress);
      // }
   }

   /*
    * Method to process storing of a return address in the given
    * register. This is used only by the "and link"
    * instructions: jal, jalr, bltzal, bgezal. If delayed branching
    * setting is off, the return address is the address of the
    * next instruction (e.g. the current PC value). If on, the
    * return address is the instruction following that, to skip over
    * the delay slot.
    *
    * The parameter is register number to receive the return address.
    */

   private void processReturnAddress(int register) {
      RegisterFile64.updateRegister(register, RegisterFile64.getProgramCounter() +
            ((Globals.getSettings().getDelayedBranchingEnabled()) ? Instruction.INSTRUCTION_LENGTH : 0));
   }

   private static class MatchMap implements Comparable {
      private int mask;
      private int maskLength; // number of 1 bits in mask
      private HashMap matchMap;

      public MatchMap(int mask, HashMap matchMap) {
         this.mask = mask;
         this.matchMap = matchMap;

         int k = 0;
         int n = mask;
         while (n != 0) {
            k++;
            n &= n - 1;
         }
         this.maskLength = k;
      }

      public boolean equals(Object o) {
         return o instanceof MatchMap && mask == ((MatchMap) o).mask;
      }

      public int compareTo(Object other) {
         MatchMap o = (MatchMap) other;
         int d = o.maskLength - this.maskLength;
         if (d == 0)
            d = this.mask - o.mask;
         return d;
      }

      public BasicInstruction find(int instr) {
         int match = Integer.valueOf(instr & mask);
         return (BasicInstruction) matchMap.get(match);
      }
   }

    /**
     * Function to round to the nearest even.
     * @param value a single-precision floating-point number.
     * @return inValue, which is rounded to the nearest even number from a single-precision floating-point number.
     */
    public static int roundToNearestEven(float value) {
        int intValue = (int) Math.round(value);
        float fraction = value - (float) intValue;
        if (fraction == 0.5f || fraction == -0.5f) {
            return intValue % 2 == 0 ? intValue : intValue - 1;
        }
        return intValue;
    }

    /**
     * Function to round to the nearest even.
     * @param value a double-precision floating-point number.
     * @return inValue, which is rounded to the nearest even number from a double-precision floating-point number.
     */
    public static int roundToNearestEven(double value) {
        long longValue = Math.round(value);
        double fraction = value - (double) longValue;
        if (fraction == 0.5 || fraction == -0.5) {
            return (int) (longValue % 2 == 0 ? longValue : longValue - 1);   
        }
        return (int) longValue;
    }

    // 假设的浮点寄存器文件类，用于处理浮点寄存器的读写操作
    static class FloatingPointRegisterFile {
        private static long[] registers = new long[32]; // 32个64位浮点寄存器
        
        // 读取单精度浮点数
        public static float getSingleValue(int register) {
            return Float.intBitsToFloat((int) registers[register]);
        }
        
        // 读取双精度浮点数
        public static double getDoubleValue(int register) {
            return Double.longBitsToDouble(registers[register]);
        }
        
        // 写入单精度浮点数
        public static void updateSingleRegister(int register, float value) {
            registers[register] = Float.floatToIntBits(value);
        }
        
        // 写入双精度浮点数
        public static void updateDoubleRegister(int register, double value) {
            registers[register] = Double.doubleToLongBits(value);
        }
    }

    // 浮点状态与控制寄存器类
    static class FCSR {
        // 异常标志位掩码
        public static final int INVALID_OPERATION = 0x1;     // 无效操作
        public static final int DIVISION_BY_ZERO = 0x2;      // 除零
        public static final int OVERFLOW = 0x4;              // 溢出
        public static final int UNDERFLOW = 0x8;             // 下溢
        public static final int INEXACT = 0x10;              // 不精确

        // 舍入模式
        public static final int ROUND_NEAREST_EVEN = 0x0;    // 向最近偶数舍入
        public static final int ROUND_TOWARD_ZERO = 0x1;     // 向零舍入
        public static final int ROUND_TOWARD_POSITIVE = 0x2; // 向上舍入
        public static final int ROUND_TOWARD_NEGATIVE = 0x3; // 向下舍入

        // 寄存器值
        private static int fcsr = 0;

        // 获取当前FCSR值
        public static int getValue() {
            return fcsr;
        }

        // 设置FCSR值
        public static void setValue(int value) {
            fcsr = value;
        }

        // 检查是否设置了指定的异常标志
        public static boolean isExceptionSet(int exception) {
            return (fcsr & exception) != 0;
        }

        // 设置异常标志
        public static void setException(int exception) {
            fcsr |= exception;
        }

        // 清除异常标志
        public static void clearException(int exception) {
            fcsr &= ~exception;
        }

        // 清除所有异常标志
        public static void clearAllExceptions() {
            fcsr &= ~(INVALID_OPERATION | DIVISION_BY_ZERO | OVERFLOW | UNDERFLOW | INEXACT);
        }

        // 获取当前舍入模式
        public static int getRoundingMode() {
            return (fcsr >> 5) & 0x3;
        }

        // 设置舍入模式
        public static void setRoundingMode(int mode) {
            fcsr = (fcsr & ~(0x3 << 5)) | ((mode & 0x3) << 5);
        }

        // 检测并更新单精度浮点数操作的异常标志
        public static void updateExceptions(float a, float b, float result, String operation) {
            // 清除之前的异常标志
            clearAllExceptions();

            // 检测无效操作
            if (Float.isNaN(result) && !Float.isNaN(a) && !Float.isNaN(b)) {
                setException(INVALID_OPERATION);
            }

            // 检测除零
            if (operation.equals("div") && b == 0.0f && a != 0.0f) {
                setException(DIVISION_BY_ZERO);
            }

            // 检测溢出
            if (Float.isInfinite(result) && !Float.isInfinite(a) && !Float.isInfinite(b)) {
                setException(OVERFLOW);
            }

            // 检测下溢
            if (Math.abs(result) > 0.0f && Math.abs(result) < Float.MIN_NORMAL) {
                setException(UNDERFLOW);
            }

            // 检测不精确
            if (operation.equals("add")) {
                float exactResult = a + b;
                if (result != exactResult) {
                    setException(INEXACT);
                }
            } else if (operation.equals("sub")) {
                float exactResult = a - b;
                if (result != exactResult) {
                    setException(INEXACT);
                }
            } else if (operation.equals("mul")) {
                float exactResult = a * b;
                if (result != exactResult) {
                    setException(INEXACT);
                }
            } else if (operation.equals("div")) {
                if (b != 0.0f) {
                    float exactResult = a / b;
                    if (result != exactResult) {
                        setException(INEXACT);
                    }
                }
            }
        }

        // 检测并更新双精度浮点数操作的异常标志
        public static void updateExceptions(double a, double b, double result, String operation) {
            // 清除之前的异常标志
            clearAllExceptions();

            // 检测无效操作
            if (Double.isNaN(result) && !Double.isNaN(a) && !Double.isNaN(b)) {
                setException(INVALID_OPERATION);
            }

            // 检测除零
            if (operation.equals("div") && b == 0.0 && a != 0.0) {
                setException(DIVISION_BY_ZERO);
            }

            // 检测溢出
            if (Double.isInfinite(result) && !Double.isInfinite(a) && !Double.isInfinite(b)) {
                setException(OVERFLOW);
            }

            // 检测下溢
            if (Math.abs(result) > 0.0 && Math.abs(result) < Double.MIN_NORMAL) {
                setException(UNDERFLOW);
            }

            // 检测不精确
            if (operation.equals("add")) {
                double exactResult = a + b;
                if (result != exactResult) {
                    setException(INEXACT);
                }
            } else if (operation.equals("sub")) {
                double exactResult = a - b;
                if (result != exactResult) {
                    setException(INEXACT);
                }
            } else if (operation.equals("mul")) {
                double exactResult = a * b;
                if (result != exactResult) {
                    setException(INEXACT);
                }
            } else if (operation.equals("div")) {
                if (b != 0.0) {
                    double exactResult = a / b;
                    if (result != exactResult) {
                        setException(INEXACT);
                    }
                }
            }
        }
    }

}
