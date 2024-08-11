package lars.loongarch.instructions;

import lars.simulator.*;
import lars.loongarch.hardware.*;
import lars.loongarch.instructions.syscalls.*;
import lars.*;

import java.awt.geom.Line2D;
import java.math.RoundingMode;
import java.util.*;
import java.io.*;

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
                        int[] operands = statement.getOperands();
                        int t2 = RegisterFile.getValue(operands[2]);
                        int t1 = RegisterFile.getValue(operands[1]);

                        int sum = t1 + t2;
                        RegisterFile.updateRegister(operands[0], sum);
                     }
                  }));

      instructionList.add(
            new BasicInstruction("sub.w $t1,$t2,$t3",
                  "substruction without overflow : set $t1 to ($t2 sub  $t3) no overflow",
                  BasicInstructionFormat.THREE_R_TYPE,
                  "00000000000100010 ccccc bbbbb aaaaa",
                  new SimulationCode() {
                     public void simulate(ProgramStatement statement) throws ProcessingException {
                        int[] operands = statement.getOperands();
                        int t2 = RegisterFile.getValue(operands[2]);
                        int t1 = RegisterFile.getValue(operands[1]);

                        int sub = t1 - t2;
                        RegisterFile.updateRegister(operands[0], sub);
                     }
                  }));

      // Tokenlist :<OPERATOR addi.w> <REGISTER_NAME ><REGISTER_NAME><INTEGER_16>
      instructionList.add(
            new BasicInstruction("addi.w $t1,$t2,-1000",
                  "Addition without overflow : set $t1 to ($t2 add  $t3) no overflow",
                  BasicInstructionFormat.TWO_R_I12_TYPE,
                  "0000001001 cccccccccccc bbbbb aaaaa",
                  new SimulationCode() {
                     public void simulate(ProgramStatement statement) throws ProcessingException {
                        int[] operands = statement.getOperands();
                        int t2 = operands[2];
                        int t1 = RegisterFile.getValue(operands[1]);

                        int sum = t1 + t2;
                        RegisterFile.updateRegister(operands[0], sum);
                     }
                  }));

       instructionList.add(
               new BasicInstruction("lu12i.w $t1,-100000",
                       "Load upper immediate : Set high-order 20 bits of $t1 to 20-bit immediate and low-order 12 bits to 0",
                       BasicInstructionFormat.ONE_R_I20_TYPE,
                       "0001010 bbbbbbbbbbbbbbbbbbbb  aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               int[] operands = statement.getOperands();
                               int t1 = operands[1];

                               int res = t1 << 12;
                               RegisterFile.updateRegister(operands[0], res);
                           }
                       }));

       /////////////////slt & sltu & slti & sltui & pcaddu12i ///////////////////////////

       instructionList.add(
               new BasicInstruction("slt $t1,$t2,$t3",
                       "Set less than : If $t2 is less than $t3, then set $t1 to 1 else set $t1 to 0",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000000100100 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               int[] operands = statement.getOperands();
                               int t1 = RegisterFile.getValue(operands[1]);
                               int t2 = RegisterFile.getValue(operands[2]);

                               int slt = (t1 < t2) ? 1 : 0;
                               RegisterFile.updateRegister(operands[0], slt);
                           }
                       }));


       instructionList.add(
               new BasicInstruction("sltu $t1,$t2,$t3",
                       "Set less than unsigned : If $t2 is less than $t3 using unsigned comparision, then set $t1 to 1 else set $t1 to 0",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000000100101 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               int[] operands = statement.getOperands();
                               int t1 = RegisterFile.getValue(operands[1]);
                               int t2 = RegisterFile.getValue(operands[2]);

                               int sltu = ((((long) t1)<<32>>>32) < (((long) t2)<<32>>>32)) ? 1 : 0;
                               RegisterFile.updateRegister(operands[0], sltu);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("slti $t1,$t2,-1000",
                       "Set less than immediate : If $t2 is less than sign-extended 12-bit immediate, then set $t1 to 1 else set $t1 to 0",
                       BasicInstructionFormat.TWO_R_I12_TYPE,
                       "0000001000 cccccccccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               int[] operands = statement.getOperands();
                               int t1 = RegisterFile.getValue(operands[1]);
                               int t2 = operands[2]<<20>>20;

                               int slti = t1 < t2 ? 1 : 0;
                               RegisterFile.updateRegister(operands[0], slti);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("sltui $t1,$t2,-1000",
                       "Set less than immediate unsigned : If $t2 is less than  sign-extended 12-bit immediate using unsigned comparison, then set $t1 to 1 else set $t1 to 0",
                       BasicInstructionFormat.TWO_R_I12_TYPE,
                       "0000001001 cccccccccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               int[] operands = statement.getOperands();
                               int t1 = RegisterFile.getValue(operands[1]);
                               int t2 = operands[2]<<20>>20;

                               int sltui = ((((long) t1)<<32>>>32) < (((long) t2)<<32>>>32)) ? 1 : 0;
                               RegisterFile.updateRegister(operands[0], sltui);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("pcaddu12i $t1,-100000",
                       "Load upper immediate : Set $t1 is 20-bit immediate and low-order 12 bits to 0 plus Program Counter",
                       BasicInstructionFormat.ONE_R_I20_TYPE,
                       "0001110 bbbbbbbbbbbbbbbbbbbb  aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               int[] operands = statement.getOperands();
                               int t1 = RegisterFile.getValue(operands[1]);
                               int t2 = t1 << 12;

                               int res = t1 + RegisterFile.getProgramCounter();
                               RegisterFile.updateRegister(operands[0], res);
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
                               int[] operands = statement.getOperands();
                               int t1 = RegisterFile.getValue(operands[1]);
                               int t2 = RegisterFile.getValue(operands[2]);

                               int and = t1 & t2;
                               RegisterFile.updateRegister(operands[0], and);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("or $t1,$t2,$t3",
                       "Bitwise OR : Set $t1 to bitwise OR of $t2 and $t3",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000000101010 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               int[] operands = statement.getOperands();
                               int t1 = RegisterFile.getValue(operands[1]);
                               int t2 = RegisterFile.getValue(operands[2]);

                               int or = t1 | t2;
                               RegisterFile.updateRegister(operands[0], or);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("nor $t1,$t2,$t3",
                       "Bitwise NOR : Set $t1 to bitwise NOR of $t2 and $t3",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000000101000 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               int[] operands = statement.getOperands();
                               int t1 = RegisterFile.getValue(operands[1]);
                               int t2 = RegisterFile.getValue(operands[2]);

                               int nor = ~(t1 | t2);
                               RegisterFile.updateRegister(operands[0], nor);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("xor $t1,$t2,$t3",
                       "Bitwise XOR : Set $t1 to bitwise XOR of $t2 and $t3",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000000101011 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               int[] operands = statement.getOperands();
                               int t1 = RegisterFile.getValue(operands[1]);
                               int t2 = RegisterFile.getValue(operands[2]);

                               int xor = t1 ^ t2;
                               RegisterFile.updateRegister(operands[0], xor);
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
                               int[] operands = statement.getOperands();
                               int t1 = RegisterFile.getValue(operands[1]);
                               int t2 = operands[2] & 0x00000FFF;

                               int andi = t1 & t2;
                               RegisterFile.updateRegister(operands[0], andi);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("ori $t1,$t2,1000",
                       "Bitwise OR immediate : Set $t1 to bitwise OR of $t2 and zero-extended 12-bit immediate",
                       BasicInstructionFormat.TWO_R_I12_TYPE,
                       "0000001110 cccccccccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               int[] operands = statement.getOperands();
                               int t1 = RegisterFile.getValue(operands[1]);
                               int t2 = operands[2] & 0x00000FFF;

                               int ori = t1 | t2;
                               RegisterFile.updateRegister(operands[0], ori);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("xori $t1,$t2,1000",
                       "Bitwise XOR immediate : Set $t1 to bitwise XOR of $t2 and zero-extended 12-bit immediate",
                       BasicInstructionFormat.TWO_R_I12_TYPE,
                       "0000001111 cccccccccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               int[] operands = statement.getOperands();
                               int t1 = RegisterFile.getValue(operands[1]);
                               int t2 = operands[2] & 0x00000FFF;

                               int xori = t1 ^ t2;
                               RegisterFile.updateRegister(operands[0], xori);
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
                               int[] operands = statement.getOperands();
                               int t1 = RegisterFile.getValue(operands[1]);
                               int t2 = RegisterFile.getValue(operands[2]);

                               int mul = t1 * t2;
                               RegisterFile.updateRegister(operands[0], mul);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("mulh.w $t1,$t2,$t3",
                       "Multiplication high without overflow : set $t1 to ($t2 mulh  $t3) no overflow",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000000111001 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               int[] operands = statement.getOperands();
                               int t1 = RegisterFile.getValue(operands[1]);
                               int t2 = RegisterFile.getValue(operands[2]);

                               long result = ((long)t1) * ((long)t2);
                               int mul = (int)(result>>32);
                               RegisterFile.updateRegister(operands[0], mul);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("mulh.wu $t1,$t2,$t3",
                       "Multiplication high unsigned without overflow : set $t1 to ($t2 mulhu  $t3) no overflow",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000000111010 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               int[] operands = statement.getOperands();
                               int t1 = RegisterFile.getValue(operands[1]);
                               int t2 = RegisterFile.getValue(operands[2]);

                               long mul = (((long) t1)<<32>>>32) * (((long) t2)<<32>>>32);
                               RegisterFile.updateRegister(operands[0],(int)(mul>>32));
                           }
                       }));

       instructionList.add(
               new BasicInstruction("div.w $t1,$t2,$t3",
                       "Division without overflow : set $t1 to ($t2 div  $t3) no overflow",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000001000000 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               int[] operands = statement.getOperands();
                               int t1 = RegisterFile.getValue(operands[1]);
                               int t2 = RegisterFile.getValue(operands[2]);

                               if (t2 == 0) {
                                   return;
                               }
                               int div = t1 / t2;
                               RegisterFile.updateRegister(operands[0],div);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("div.wu $t1,$t2,$t3",
                       "Division unsigned without overflow: set $t1 to ( $t2 divu  $t3) no overflow",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000001000010 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               int[] operands = statement.getOperands();
                               int t1 = RegisterFile.getValue(operands[1]);
                               int t2 = RegisterFile.getValue(operands[2]);

                               if (t2 == 0) {
                                   return;
                               }
                               int div = (int)((((long) t1)<<32>>>32) / (((long) t2)<<32>>>32));
                               RegisterFile.updateRegister(operands[0],div);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("mod.w $t1,$t2,$t3",
                       "module without overflow : set $t1 to ($t2 mod  $t3) no overflow",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000001000001 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               int[] operands = statement.getOperands();
                               int t1 = RegisterFile.getValue(operands[1]);
                               int t2 = RegisterFile.getValue(operands[2]);

                               if (t2 == 0) {
                                   return;
                               }
                               int mod = t1 % t2;
                               RegisterFile.updateRegister(operands[0],mod);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("mod.wu $t1,$t2,$t3",
                       "module unsigned without overflow : set $t1 to ($t2 modu  $t3) no overflow",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000001000011 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               int[] operands = statement.getOperands();
                               int t1 = RegisterFile.getValue(operands[1]);
                               int t2 = RegisterFile.getValue(operands[2]);

                               if (t2 == 0) {
                                   return;
                               }
                               int modu = (int)((((long) t1)<<32>>>32) % (((long) t2)<<32>>>32));
                               RegisterFile.updateRegister(operands[0],modu);
                           }
                       }));

       /////////////////////////////sll & srl & sra & slli & srli & srai/////////////////////////////////////

       instructionList.add(
               new BasicInstruction("sll.w $t1,$t2,$t3",
                       "Shift left logical variable : Set $t1 to result of shifting $t2 left by number of bits specified by value in low-order 5 bits of $t3",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000000101110 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               int[] operands = statement.getOperands();
                               int t1 = RegisterFile.getValue(operands[1]);
                               int t2 = RegisterFile.getValue(operands[2]);

                               int sll = t1 <<(t2 & 0x0000001F);
                               RegisterFile.updateRegister(operands[0],sll);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("srl.w $t1,$t2,$t3",
                       "Shift right logical variable : Set $t1 to result of shifting $t2 right by number of bits specified by value in low-order 5 bits of $t3",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000000101111 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               int[] operands = statement.getOperands();
                               int t1 = RegisterFile.getValue(operands[1]);
                               int t2 = RegisterFile.getValue(operands[2]);

                               int srl = t1 >>>(t2 & 0x0000001F);
                               RegisterFile.updateRegister(operands[0],srl);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("sra.w $t1,$t2,$t3",
                       "Shift right arithmetic variable : Set $t1 to result of sign-extended shifting $t2 right by number of bits specified by value in low-order 5 bits of $t3",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000000110000 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               int[] operands = statement.getOperands();
                               int t1 = RegisterFile.getValue(operands[1]);
                               int t2 = RegisterFile.getValue(operands[2]);

                               int sra = t1 >>(t2 & 0x0000001F);
                               RegisterFile.updateRegister(operands[0],sra);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("slli.w $t1,$t2,10",
                       "Shift left logical : Set $t1 to result of shifting $t2 left by number of bits specified by immediate",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000010000001 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               int[] operands = statement.getOperands();
                               int t1 = RegisterFile.getValue(operands[1]);
                               int t2 = operands[2];

                               int slli = t1 << t2;
                               RegisterFile.updateRegister(operands[0],slli);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("srli.w $t1,$t2,10",
                       "Shift right logical : Set $t1 to result of shifting $t2 right by number of bits specified by immediate",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000010001001 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               int[] operands = statement.getOperands();
                               int t1 = RegisterFile.getValue(operands[1]);
                               int t2 = operands[2];

                               int srli = t1 >>> t2;
                               RegisterFile.updateRegister(operands[0],srli);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("srai.w $t1,$t2,10",
                       "Shift right arithmetic : Set $t1 to result of sign-extended shifting $t2 right by number of bits specified by immediate",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000000010010001 ccccc bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               int[] operands = statement.getOperands();
                               int t1 = RegisterFile.getValue(operands[1]);
                               int t2 = operands[2];

                               int srai = t1 >> t2 ;
                               RegisterFile.updateRegister(operands[0],srai);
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
                        int[] operands = statement.getOperands();

                        if (RegisterFile.getValue(operands[0]) == RegisterFile.getValue(operands[1])) {
                           processBranch(operands[2]);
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
                        int[] operands = statement.getOperands();

                        if (RegisterFile.getValue(operands[0]) != RegisterFile.getValue(operands[1])) {
                           processBranch(operands[2]);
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
                        int[] operands = statement.getOperands();

                        if (RegisterFile.getValue(operands[0]) < RegisterFile.getValue(operands[1])) {
                           processBranch(operands[2]);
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
                        int[] operands = statement.getOperands();

                        if (RegisterFile.getValue(operands[0]) > RegisterFile.getValue(operands[1])) {
                           processBranch(operands[2]);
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
                        int[] operands = statement.getOperands();

                        if ((((long)RegisterFile.getValue(operands[0])<<32)>>>32) <= (((long)RegisterFile.getValue(operands[1])<<32)>>>32)) {
                           processBranch(operands[2]);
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
                        int[] operands = statement.getOperands();

                        if ((((long)RegisterFile.getValue(operands[0])<<32)>>>32) >= (((long)RegisterFile.getValue(operands[1])<<32)>>>32)) {
                           processBranch(operands[2]);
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
                        int[] operands = statement.getOperands();

                        processBranch(operands[0]);
                     }
                  }));

      instructionList.add(
            new BasicInstruction("bl label",
                  "Branch unconditionally   : Branch to statement at label's address and save next instruction address to $ra",
                  BasicInstructionFormat.I26_TYPE,
                  "010101  aaaaa aaaaa   aaaaa aaaaaa aaaaa ",
                  new SimulationCode() {
                     public void simulate(ProgramStatement statement) throws ProcessingException {
                        int[] operands = statement.getOperands();
                        RegisterFile.updateRegister(1, RegisterFile.getProgramCounter());
                        processBranch(operands[0]);

                     }
                  }));

      instructionList.add(
            new BasicInstruction("jirl $t1,$t2,label",
                  "Jumps to the address of the immediate number plus register and link: Set $t1 to Program Counter (return address) then jump to statement at the address of the immediate number plus register ",
                  BasicInstructionFormat.JUMP_TYPE,
                  "010011 ccccc ccccc ccccc c bbbbb aaaaa ",
                  new SimulationCode() {
                     public void simulate(ProgramStatement statement) throws ProcessingException {
                        int[] operands = statement.getOperands();

                        RegisterFile.updateRegister(operands[0], RegisterFile.getProgramCounter());
                        processJump(RegisterFile.getValue( operands[1]) + (operands[2] << 2));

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
                               int[] operands = statement.getOperands();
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
                        findAndSimulateSyscall(RegisterFile.getValue(11), statement);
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
                        int[] operands = statement.getOperands();
                        try {
                           RegisterFile.updateRegister(operands[0],
                                 ((Globals.memory.getWord(
                                       RegisterFile.getValue(operands[1]) + operands[2])) << 24) >> 24);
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
                        int[] operands = statement.getOperands();
                        try {
                           RegisterFile.updateRegister(operands[0],
                                 ((Globals.memory.getWord(
                                       RegisterFile.getValue(operands[1]) + operands[2])) << 16) >> 16);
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
                        int[] operands = statement.getOperands();
                        try {
                           RegisterFile.updateRegister(operands[0],
                                 (Globals.memory.getWord(
                                       RegisterFile.getValue(operands[1]) + operands[2])));
                        } catch (AddressErrorException e) {
                           throw new ProcessingException(statement, e);
                        }

                     }
                  }));

      instructionList.add(
            new BasicInstruction("ld.bu $t1,$t2,-1000",
                  "Load a Byte : set $t1 to the first byte of contents of effective memory word address",
                  BasicInstructionFormat.TWO_R_I12_TYPE,
                  " 0010101000   ccccc ccccc cc  bbbbb aaaaa ",
                  new SimulationCode() {
                     public void simulate(ProgramStatement statement) throws ProcessingException {
                        int[] operands = statement.getOperands();
                        try {
                           RegisterFile.updateRegister(operands[0],
                                 (Globals.memory.getWord(
                                       RegisterFile.getValue(operands[1]) + operands[2])) & 0xff);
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
                        int[] operands = statement.getOperands();
                        try {
                           RegisterFile.updateRegister(operands[0],
                                 (Globals.memory.getWord(
                                       RegisterFile.getValue(operands[1]) + operands[2])) & 0xffff);
                        } catch (AddressErrorException e) {
                           throw new ProcessingException(statement, e);
                        }

                     }
                  }));

      instructionList.add(
            new BasicInstruction("st.b $t1,$t2,-1000",
                  "Store word : Store contents of $t1 into effective memory word address",
                  BasicInstructionFormat.TWO_R_I12_TYPE,
                  " 0010100100   ccccc ccccc cc  bbbbb aaaaa ",
                  new SimulationCode() {
                     public void simulate(ProgramStatement statement) throws ProcessingException {
                        int[] operands = statement.getOperands();
                        try {
                           Globals.memory.setWord(
                                 RegisterFile.getValue(operands[1]) + operands[2],
                                 RegisterFile.getValue(operands[0]),1);
                        } catch (AddressErrorException e) {
                           throw new ProcessingException(statement, e);
                        }

                     }
                  }));

      instructionList.add(
            new BasicInstruction("st.h $t1,$t2,-1000",
                  "Store word : Store contents of $t1 into effective memory word address",
                  BasicInstructionFormat.TWO_R_I12_TYPE,
                  " 0010100101   ccccc ccccc cc  bbbbb aaaaa ",
                  new SimulationCode() {
                     public void simulate(ProgramStatement statement) throws ProcessingException {
                        int[] operands = statement.getOperands();
                        try {
                           Globals.memory.setWord(
                                 RegisterFile.getValue(operands[1]) + operands[2],
                                 RegisterFile.getValue(operands[0]),2);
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
                        int[] operands = statement.getOperands();
                        try {
                           Globals.memory.setWord(
                                 RegisterFile.getValue(operands[1]) + operands[2],
                                 RegisterFile.getValue(operands[0]),4);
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
                        int[] operands = statement.getOperands();
                        RegisterFile.updateRegister(operands[0], RegisterFile.getStableCounterHighRegister().getValue());

                     }
                  }));
      instructionList.add(
            new BasicInstruction("rdcntvl.w $t1",
                  " Read Timer value : Set $t1 to the lower 32 bits of StableCounter",
                  BasicInstructionFormat.THREE_R_TYPE,
                  "000000000000000001100000000aaaaa",
                  new SimulationCode() {
                     public void simulate(ProgramStatement statement) throws ProcessingException {
                        int[] operands = statement.getOperands();
                        RegisterFile.updateRegister(operands[0], RegisterFile.getStableCounterLowRegister().getValue());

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
                               int[] operands = statement.getOperands();
                               //exception
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue(operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue(operands[2]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }

                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               int nan=FloatingException.getPriorityNan(src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble(operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterFloat(operands[0], Float.floatToIntBits(result));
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
                               int[] operands = statement.getOperands();
                               //exception
                               ArrayList<Integer> exception = new ArrayList<>();
                               long src1Raw=Coprocessor1.get64bitValue(operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue(operands[2]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }

                               //判断是否存在NaN
                               long nan=FloatingException.getPriorityNan(src1Raw,src2Raw);
                               if(nan!=0){
                                   result=nan;
                               }

                               Coprocessor1.updateRegisterDouble(operands[0],Double.doubleToLongBits(result));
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
                               int[] operands = statement.getOperands();
                               //exception
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue(operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue(operands[2]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }

                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               int nan=FloatingException.getPriorityNan(src1Raw,src2Raw);
                               if(nan!=0){
                                   result=nan;
                               }

                               Coprocessor1.updateRegisterFloat(operands[0], Float.floatToIntBits(result));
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
                               int[] operands = statement.getOperands();
                               //exception
                               ArrayList<Integer> exception = new ArrayList<>();
                               long src1Raw=Coprocessor1.get64bitValue(operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue(operands[2]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }

                               //判断是否存在NaN
                               long nan=FloatingException.getPriorityNan(src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble(operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterDouble(operands[0], Double.doubleToLongBits(result));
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
                               int[] operands = statement.getOperands();
                               //exception
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue(operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue(operands[2]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }

                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               int nan=FloatingException.getPriorityNan(src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble(operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterFloat(operands[0], Float.floatToIntBits(result));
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
                               int[] operands = statement.getOperands();
                               //exception
                               ArrayList<Integer> exception = new ArrayList<>();
                               long src1Raw=Coprocessor1.get64bitValue(operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue(operands[2]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }

                               //判断是否存在NaN
                               long nan=FloatingException.getPriorityNan(src1Raw,src2Raw);
                               if(nan!=0){
                                   result=nan;
                               }

                               Coprocessor1.updateRegisterDouble(operands[0],Double.doubleToLongBits(result));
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
                               int[] operands = statement.getOperands();
                               //exception
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue(operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue(operands[2]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }

                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               int nan=FloatingException.getPriorityNan(src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble(operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterFloat(operands[0], Float.floatToIntBits(result));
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
                               int[] operands = statement.getOperands();
                               //exception
                               ArrayList<Integer> exception = new ArrayList<>();
                               long src1Raw=Coprocessor1.get64bitValue(operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue(operands[2]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }

                               //判断是否存在NaN
                               long nan=FloatingException.getPriorityNan(src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble(operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterDouble(operands[0], Double.doubleToLongBits(result));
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue(operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue(operands[2]);
                               int src3Raw=Coprocessor1.get32bitValue(operands[3]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }

                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               int nan=FloatingException.getPriorityNan(src3Raw,src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble(operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterFloat(operands[0], Float.floatToIntBits(result));
                               }

                               Coprocessor1.updateRegisterFloat(operands[0], Float.floatToIntBits(result));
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               long src1Raw=Coprocessor1.get64bitValue(operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue(operands[2]);
                               long src3Raw=Coprocessor1.get64bitValue(operands[3]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }

                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               long nan=FloatingException.getPriorityNan(src3Raw,src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble(operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterDouble(operands[0], Double.doubleToLongBits(result));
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue(operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue(operands[2]);
                               int src3Raw=Coprocessor1.get32bitValue(operands[3]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }

                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               int nan=FloatingException.getPriorityNan(src3Raw,src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble(operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterFloat(operands[0], Float.floatToIntBits(result));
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               long src1Raw=Coprocessor1.get64bitValue(operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue(operands[2]);
                               long src3Raw=Coprocessor1.get64bitValue(operands[3]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }

                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               long nan=FloatingException.getPriorityNan(src3Raw,src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble(operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterDouble(operands[0], Double.doubleToLongBits(result));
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue(operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue(operands[2]);
                               int src3Raw=Coprocessor1.get32bitValue(operands[3]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }

                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               int nan=FloatingException.getPriorityNan(src3Raw,src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble(operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterFloat(operands[0], Float.floatToIntBits(result));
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               long src1Raw=Coprocessor1.get64bitValue(operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue(operands[2]);
                               long src3Raw=Coprocessor1.get64bitValue(operands[3]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }

                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               long nan=FloatingException.getPriorityNan(src3Raw,src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble(operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterDouble(operands[0], Double.doubleToLongBits(result));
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue(operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue(operands[2]);
                               int src3Raw=Coprocessor1.get32bitValue(operands[3]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }

                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               int nan=FloatingException.getPriorityNan(src3Raw,src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble(operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterFloat(operands[0], Float.floatToIntBits(result));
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               long src1Raw=Coprocessor1.get64bitValue(operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue(operands[2]);
                               long src3Raw=Coprocessor1.get64bitValue(operands[3]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }

                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               long nan=FloatingException.getPriorityNan(src3Raw,src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble(operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterDouble(operands[0], Double.doubleToLongBits(result));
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue(operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue(operands[2]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               int nan=FloatingException.getPriorityNan(src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble(operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterDouble(operands[0], Double.doubleToLongBits(result));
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               long src1Raw=Coprocessor1.get64bitValue(operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue(operands[2]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               long nan=FloatingException.getPriorityNan(src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble(operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterDouble(operands[0], Double.doubleToLongBits(result));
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue(operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue(operands[2]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               int nan=FloatingException.getPriorityNan(src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble(operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterDouble(operands[0], Double.doubleToLongBits(result));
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               long src1Raw=Coprocessor1.get64bitValue(operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue(operands[2]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               long nan=FloatingException.getPriorityNan(src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble(operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterDouble(operands[0], Double.doubleToLongBits(result));                               }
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue(operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue(operands[2]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               int nan=FloatingException.getPriorityNan(src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble(operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterDouble(operands[0], Double.doubleToLongBits(result));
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               long src1Raw=Coprocessor1.get64bitValue(operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue(operands[2]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               long nan=FloatingException.getPriorityNan(src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble(operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterDouble(operands[0], Double.doubleToLongBits(result));                               }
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue(operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue(operands[2]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               int nan=FloatingException.getPriorityNan(src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble(operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterDouble(operands[0], Double.doubleToLongBits(result));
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               long src1Raw=Coprocessor1.get64bitValue(operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue(operands[2]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               long nan=FloatingException.getPriorityNan(src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble(operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterDouble(operands[0], Double.doubleToLongBits(result));                               }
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue(operands[1]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               if(FloatingException.isQNaN(src1Raw)){
                                   Coprocessor1.updateRegisterFloat(operands[0], src1Raw);
                               }
                               else{
                                   Coprocessor1.updateRegisterFloat(operands[0], Float.floatToIntBits(result));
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               long src1Raw=Coprocessor1.get64bitValue(operands[1]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               if(FloatingException.isQNaN(src1Raw)){
                                   Coprocessor1.updateRegisterDouble(operands[0],src1Raw);
                               }
                               else{
                                   Coprocessor1.updateRegisterDouble(operands[0],Double.doubleToLongBits(result));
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue(operands[1]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               if(FloatingException.isQNaN(src1Raw)){
                                   Coprocessor1.updateRegisterFloat(operands[0], src1Raw);
                               }
                               else{
                                   Coprocessor1.updateRegisterFloat(operands[0], Float.floatToIntBits(result));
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                                              long src1Raw=Coprocessor1.get64bitValue(operands[1]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               if(FloatingException.isQNaN(src1Raw)){
                                   Coprocessor1.updateRegisterDouble(operands[0],src1Raw);
                               }
                               else{
                                   Coprocessor1.updateRegisterDouble(operands[0],Double.doubleToLongBits(result));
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue(operands[1]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               if(FloatingException.isQNaN(src1Raw)){
                                   Coprocessor1.updateRegisterFloat(operands[0], src1Raw);
                               }
                               else{
                                   Coprocessor1.updateRegisterFloat(operands[0], Float.floatToIntBits(result));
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                                              long src1Raw=Coprocessor1.get64bitValue(operands[1]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               if(FloatingException.isQNaN(src1Raw)){
                                   Coprocessor1.updateRegisterDouble(operands[0],src1Raw);
                               }
                               else{
                                   Coprocessor1.updateRegisterDouble(operands[0],Double.doubleToLongBits(result));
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue(operands[1]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               if(FloatingException.isQNaN(src1Raw)){
                                   Coprocessor1.updateRegisterFloat(operands[0], src1Raw);
                               }
                               else{
                                   Coprocessor1.updateRegisterFloat(operands[0], Float.floatToIntBits(result));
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                                              long src1Raw=Coprocessor1.get64bitValue(operands[1]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               if(FloatingException.isQNaN(src1Raw)){
                                   Coprocessor1.updateRegisterDouble(operands[0],src1Raw);
                               }
                               else{
                                   Coprocessor1.updateRegisterDouble(operands[0],Double.doubleToLongBits(result));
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue(operands[1]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               if(FloatingException.isQNaN(src1Raw)){
                                   Coprocessor1.updateRegisterFloat(operands[0], src1Raw);
                               }
                               else{
                                   Coprocessor1.updateRegisterFloat(operands[0], Float.floatToIntBits(result));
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                                              long src1Raw=Coprocessor1.get64bitValue(operands[1]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               if(FloatingException.isQNaN(src1Raw)){
                                   Coprocessor1.updateRegisterDouble(operands[0],src1Raw);
                               }
                               else{
                                   Coprocessor1.updateRegisterDouble(operands[0],Double.doubleToLongBits(result));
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue(operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue(operands[2]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               int nan=FloatingException.getPriorityNan(src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble(operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterDouble(operands[0], Double.doubleToLongBits(result));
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               long src1Raw=Coprocessor1.get64bitValue(operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue(operands[2]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               long nan=FloatingException.getPriorityNan(src1Raw,src2Raw);
                               if(nan!=0){
                                   Coprocessor1.updateRegisterDouble(operands[0],nan);
                               }
                               else{
                                   Coprocessor1.updateRegisterDouble(operands[0], Double.doubleToLongBits(result));                               }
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
                               int[] operands = statement.getOperands();
                               int src1Raw=Coprocessor1.get32bitValue(operands[1]);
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
                               Coprocessor1.updateRegisterFloat(operands[0], result);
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
                               int[] operands = statement.getOperands();
                                                              long src1Raw=Coprocessor1.get64bitValue(operands[1]);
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
                               Coprocessor1.updateRegisterDouble(operands[0],result);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue(operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue(operands[2]);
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
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //判断比较结果
                               Coprocessor1.clearConditionFlag(operands[0]);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fcmp.caf.d $fcc0,$f1,$f2",
                       "Floating point comparison double precision : Set Coprocessor 1 condition flag specified by immediate to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100001000000 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               long src1Raw=Coprocessor1.get64bitValue(operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue(operands[2]);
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
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //判断比较结果
                               Coprocessor1.clearConditionFlag(operands[0]);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue(operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue(operands[2]);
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
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag(operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag(operands[0]);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                      long src1Raw=Coprocessor1.get64bitValue(operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue(operands[2]);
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
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag(operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag(operands[0]);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue(operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue(operands[2]);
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
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag(operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag(operands[0]);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                      long src1Raw=Coprocessor1.get64bitValue(operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue(operands[2]);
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
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag(operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag(operands[0]);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue(operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue(operands[2]);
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
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag(operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag(operands[0]);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                      long src1Raw=Coprocessor1.get64bitValue(operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue(operands[2]);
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
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag(operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag(operands[0]);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue(operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue(operands[2]);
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
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag(operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag(operands[0]);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                      long src1Raw=Coprocessor1.get64bitValue(operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue(operands[2]);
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
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag(operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag(operands[0]);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue(operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue(operands[2]);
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
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag(operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag(operands[0]);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                      long src1Raw=Coprocessor1.get64bitValue(operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue(operands[2]);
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
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag(operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag(operands[0]);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue(operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue(operands[2]);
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
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag(operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag(operands[0]);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                      long src1Raw=Coprocessor1.get64bitValue(operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue(operands[2]);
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
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag(operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag(operands[0]);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue(operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue(operands[2]);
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
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag(operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag(operands[0]);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                      long src1Raw=Coprocessor1.get64bitValue(operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue(operands[2]);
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
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag(operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag(operands[0]);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue(operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue(operands[2]);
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
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag(operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag(operands[0]);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                      long src1Raw=Coprocessor1.get64bitValue(operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue(operands[2]);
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
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag(operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag(operands[0]);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue(operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue(operands[2]);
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
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag(operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag(operands[0]);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                      long src1Raw=Coprocessor1.get64bitValue(operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue(operands[2]);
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
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag(operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag(operands[0]);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue(operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue(operands[2]);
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
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag(operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag(operands[0]);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                      long src1Raw=Coprocessor1.get64bitValue(operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue(operands[2]);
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
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag(operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag(operands[0]);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue(operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue(operands[2]);
                               float src1 = Float.intBitsToFloat(src1Raw);
                               float src2 = Float.intBitsToFloat(src2Raw);
                               //发信异常检测和静默异常检测
                               if(FloatingException.isContainQNaN(src1Raw,src2Raw)) {
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               Coprocessor1.updateRegisterFloat(Coprocessor1.cfrNum,0);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("fcmp.saf.d $fcc0,$f1,$f2",
                       "Floating point comparison double precision : Set Coprocessor 1 condition flag specified by immediate to false",
                       BasicInstructionFormat.FLOAT_COMPARE_TYPE,
                       "00001100001000001 ccccc bbbbb 00 aaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                      long src1Raw=Coprocessor1.get64bitValue(operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue(operands[2]);
                               double src1 = Double.longBitsToDouble(src1Raw);
                               double src2 = Double.longBitsToDouble(src2Raw);
                               //发信异常检测和静默异常检测
                               if(FloatingException.isContainQNaN(src1Raw,src2Raw)) {
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //异常判断
                               int ex = FloatingException.isFloatingTrapIn(exception);
                               if (ex != -1) {
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               Coprocessor1.updateRegisterFloat(Coprocessor1.cfrNum,0);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue(operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue(operands[2]);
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
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag(operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag(operands[0]);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                      long src1Raw=Coprocessor1.get64bitValue(operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue(operands[2]);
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
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag(operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag(operands[0]);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue(operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue(operands[2]);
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
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag(operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag(operands[0]);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                      long src1Raw=Coprocessor1.get64bitValue(operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue(operands[2]);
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
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag(operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag(operands[0]);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue(operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue(operands[2]);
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
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag(operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag(operands[0]);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                      long src1Raw=Coprocessor1.get64bitValue(operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue(operands[2]);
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
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag(operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag(operands[0]);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue(operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue(operands[2]);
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
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag(operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag(operands[0]);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                      long src1Raw=Coprocessor1.get64bitValue(operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue(operands[2]);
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
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag(operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag(operands[0]);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue(operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue(operands[2]);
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
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag(operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag(operands[0]);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                      long src1Raw=Coprocessor1.get64bitValue(operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue(operands[2]);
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
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag(operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag(operands[0]);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue(operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue(operands[2]);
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
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag(operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag(operands[0]);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                      long src1Raw=Coprocessor1.get64bitValue(operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue(operands[2]);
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
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag(operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag(operands[0]);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue(operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue(operands[2]);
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
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag(operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag(operands[0]);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                      long src1Raw=Coprocessor1.get64bitValue(operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue(operands[2]);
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
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag(operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag(operands[0]);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue(operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue(operands[2]);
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
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag(operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag(operands[0]);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                      long src1Raw=Coprocessor1.get64bitValue(operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue(operands[2]);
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
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag(operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag(operands[0]);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue(operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue(operands[2]);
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
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag(operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag(operands[0]);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                      long src1Raw=Coprocessor1.get64bitValue(operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue(operands[2]);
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
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag(operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag(operands[0]);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue(operands[1]);
                               int src2Raw=Coprocessor1.get32bitValue(operands[2]);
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
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag(operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag(operands[0]);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                      long src1Raw=Coprocessor1.get64bitValue(operands[1]);
                               long src2Raw=Coprocessor1.get64bitValue(operands[2]);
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
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               //写回
                               if(temp){
                                   Coprocessor1.setConditionFlag(operands[0]);
                               }
                               else{
                                   Coprocessor1.clearConditionFlag(operands[0]);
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
                            int[] operands = statement.getOperands();
                            ArrayList<Integer> exception = new ArrayList<>();
                            long src1Raw=Coprocessor1.get64bitValue(operands[1]);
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
                                    throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                                }
                                if(FloatingException.isSNaN(src1Raw)){
                                    Coprocessor1.updateRegisterFloat(operands[0], FloatingException.getQNaNFromSNanNarrow(src1Raw));
                                }
                                else{
                                    Coprocessor1.updateRegisterFloat(operands[0], Float.floatToIntBits(result));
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1Raw=Coprocessor1.get32bitValue(operands[1]);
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
                                   throw new ProcessingException(statement, FloatingException.getExceptionMessage(ex), ex, (Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8);
                               }
                               if(FloatingException.isSNaN(src1Raw)){
                                   Coprocessor1.updateRegisterDouble(operands[0], FloatingException.getQNaNFromSNanWide(src1Raw));
                               }
                               else{
                                   Coprocessor1.updateRegisterDouble(operands[0], Double.doubleToLongBits(result));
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1=Coprocessor1.get32bitValue(operands[1]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               Coprocessor1.updateRegisterFloat(operands[0], Float.floatToIntBits(result));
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                               int src1=Coprocessor1.get32bitValue(operands[1]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               Coprocessor1.updateRegisterDouble(operands[0],Double.doubleToLongBits(result));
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                                              int src1Raw=Coprocessor1.get32bitValue(operands[1]);
                               float src1=Float.intBitsToFloat(src1Raw);
                               Quadruple operator1=new Quadruple(src1);
                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)){
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //运算后舍入
                               int result;
                               switch ((Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8){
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               Coprocessor1.updateRegisterFloat(operands[0], result);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                                              long src1Raw=Coprocessor1.get64bitValue(operands[1]);
                               double src1=Double.longBitsToDouble(src1Raw);
                               Quadruple operator1=new Quadruple(src1);
                               //非法操作异常
                               if(FloatingException.isSNaN(src1Raw)){
                                   exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //运算后舍入
                               int result;
                               switch ((Coprocessor0.getValue(Coprocessor0.FCSR3) & 0x0000_0300) >> 8) {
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               Coprocessor1.updateRegisterFloat(operands[0],result);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                                              int src1Raw=Coprocessor1.get32bitValue(operands[1]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               Coprocessor1.updateRegisterFloat(operands[0], result);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                                              long src1Raw=Coprocessor1.get64bitValue(operands[1]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               Coprocessor1.updateRegisterFloat(operands[0], result);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                                              int src1Raw=Coprocessor1.get32bitValue(operands[1]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               Coprocessor1.updateRegisterFloat(operands[0], result);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                                              long src1Raw=Coprocessor1.get64bitValue(operands[1]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               Coprocessor1.updateRegisterFloat(operands[0], result);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                                              int src1Raw=Coprocessor1.get32bitValue(operands[1]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               Coprocessor1.updateRegisterFloat(operands[0], result);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                                              long src1Raw=Coprocessor1.get64bitValue(operands[1]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               Coprocessor1.updateRegisterFloat(operands[0], result);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                                              int src1Raw=Coprocessor1.get32bitValue(operands[1]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               Coprocessor1.updateRegisterFloat(operands[0], result);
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
                               int[] operands = statement.getOperands();
                               ArrayList<Integer> exception = new ArrayList<>();
                                                              long src1Raw=Coprocessor1.get64bitValue(operands[1]);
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
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               Coprocessor1.updateRegisterFloat(operands[0], result);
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
                               int[] operands = statement.getOperands();
                               Coprocessor1.updateRegisterFloat(operands[0], Coprocessor1.get32bitValue(operands[1]));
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
                               int[] operands = statement.getOperands();
                               Coprocessor1.updateRegisterDouble(operands[0], Coprocessor1.get64bitValue(operands[1]));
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
                               int[] operands = statement.getOperands();
                               if (Coprocessor1.getConditionFlag(operands[3])== 0) {
                                   Coprocessor1.updateRegisterDouble(operands[0], Coprocessor1.get64bitValue(operands[1]));
                               } else {
                                   Coprocessor1.updateRegisterDouble(operands[0], Coprocessor1.get64bitValue(operands[2]));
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
                               int[] operands = statement.getOperands();
                               long rjValue = RegisterFile.getValue(operands[1]);
                               //将rj的值的低32位写入到浮点寄存器fd中
                               Coprocessor1.updateRegisterDouble(operands[0], rjValue);
                           }
                       }));

       instructionList.add(
               new BasicInstruction("movgr2frh.w $f0,$t1",
                       "High 32bit assignment: When the $t1 value is written to the high 32 bit of $f0, the low 32 bit value of $f0 is unchanged",
                       BasicInstructionFormat.TWO_R_TYPE,
                       "0000000100010100101011 bbbbb aaaaa",
                       new SimulationCode() {
                           public void simulate(ProgramStatement statement) throws ProcessingException {
                               int[] operands = statement.getOperands();
                               long rjValue = RegisterFile.getValue(operands[1]);
                               //从浮点寄存器fd获取低32位值
                               int fdLow = Coprocessor1.get32bitValue(operands[0]);
                               //将rj的值的高32位写入到浮点寄存器fd中
                               long fdHigh = ((rjValue)<<32) + (fdLow);
                               Coprocessor1.updateRegisterDouble(operands[0], fdHigh);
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
                               int[] operands = statement.getOperands();
                               int low32Bits = Float.floatToIntBits(Coprocessor1.get32bitValue(operands[1]));
                               RegisterFile.updateRegister(operands[0], low32Bits);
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
                               int[] operands = statement.getOperands();
                               int high32Bits = Float.floatToIntBits(Coprocessor1.get64bitValue(operands[1]) >> 32);
                               RegisterFile.updateRegister(operands[0], high32Bits);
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
                               int[] operands = statement.getOperands();
                               if(operands[0]!=0){
                                   Coprocessor0.updateRegister(operands[0],RegisterFile.getValue(operands[1]));
                               }
                               else{
                                   Coprocessor0.updateRegister(1,RegisterFile.getValue(operands[1]));
                                   Coprocessor0.updateRegister(2,RegisterFile.getValue(operands[1]));
                                   Coprocessor0.updateRegister(3,RegisterFile.getValue(operands[1]));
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
                               int[] operands = statement.getOperands();
                               RegisterFile.updateRegister(operands[0],Coprocessor0.getValue(operands[1]));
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
                               int[] operands = statement.getOperands();
                               int lowestBit = Coprocessor1.get32bitValue(operands[1]) & 0x1; //获取浮点寄存器$f1的最低一位的值
                               if(lowestBit==1){
                                   Coprocessor1.setConditionFlag(operands[0]);//将最低一位的值写入条件标志寄存器$cd
                               }
                               else{
                                   Coprocessor1.clearConditionFlag(operands[0]);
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
                               int[] operands = statement.getOperands();
                               int lowestBit = Coprocessor1.getConditionFlag(operands[1]);
                               Coprocessor1.updateRegisterDouble(operands[0], lowestBit);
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
                               int[] operands = statement.getOperands();
                               int lowestBit = RegisterFile.getValue(operands[1]) & 0x1;
                               if(lowestBit==1){
                                   Coprocessor1.setConditionFlag(operands[0]);//将最低一位的值写入条件标志寄存器$cd
                               }
                               else{
                                   Coprocessor1.clearConditionFlag(operands[0]);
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
                               int[] operands = statement.getOperands();
                               int lowestBit = Coprocessor1.getConditionFlag(operands[1]);
                               RegisterFile.updateRegister(operands[0], lowestBit);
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
                               int[] operands = statement.getOperands();
                               if (Coprocessor1.getConditionFlag(operands[0])== 0) {
                                   processBranch(operands[1]);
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
                               int[] operands = statement.getOperands();
                               if (Coprocessor1.getConditionFlag(operands[0])!= 0) {
                                   processBranch(operands[1]);
                               }
                           }
                       }));
       //---------------------------------------浮点普通访存指令----------------------------------------------//
//----------------------------------FLD.{S/D},FST.{S/D}----------------------------------------------//
       //-----------------------------------------------------------------------------------------------------//
       instructionList.add(
               new BasicInstruction("fld.s $f1,$t2,-1000",
                       "Load word into Coprocessor 1 (FPU) : Set $f1 to 32-bit value from effective memory word address",
                       BasicInstructionFormat.TWO_R_I12_TYPE,
                       "0010101100 cccccccccccc bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               int[] operands = statement.getOperands();
                               try
                               {
                                   Coprocessor1.updateRegisterFloat(operands[0],
                                           Globals.memory.getWord(
                                                   RegisterFile.getValue(operands[1]) + operands[2]));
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
                               int[] operands = statement.getOperands();
                               // IF statement added by DPS 13-July-2011.
                               if (!Globals.memory.doublewordAligned(RegisterFile.getValue(operands[1]) + operands[2])) {
                                   throw new ProcessingException(statement,
                                           new AddressErrorException("address not aligned on doubleword boundary ",
                                                   Exceptions.ALIGN_EXCEPTION, RegisterFile.getValue(operands[1]) + operands[2]));
                                   /*
                                   if(){
                                    throw new ProcessingException(statement，"异常信息"，异常，)
                                   }
                                    */
                               }
                               try//小端编址，高字节存放在低地址
                               {//高低位拼接
                                   Coprocessor1.updateRegisterDouble(operands[0],
                                           Globals.memory.getWord(
                                                   RegisterFile.getValue(operands[1]) + operands[2])+
                                                   ((long)(Globals.memory.getWord(
                                                           RegisterFile.getValue(operands[1]) + operands[2]+4))<<32));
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
                               int[] operands = statement.getOperands();
                               try {
                                   int memoryAddress = RegisterFile.getValue(operands[1]) + operands[2];
                                   int data = Coprocessor1.get32bitValue(operands[0]) & 0xFFFFFFFF;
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
                               int[] operands = statement.getOperands();
                               try {
                                   int memoryAddress = RegisterFile.getValue(operands[1]) + operands[2];
                                   long data = Coprocessor1.get64bitValue(operands[0]);
                                   Globals.memory.setWord(memoryAddress, (int)(data));
                                   Globals.memory.setWord(memoryAddress+4,(int)(data>>32));
                               } catch (AddressErrorException e) {
                                   throw new ProcessingException(statement, e);
                               }
                           }
                       }));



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
      // DelayedBranch.register(RegisterFile.getProgramCounter() + (displacement <<
      // 2));
      // } else {
      // Decrement needed because PC has already been incremented
      RegisterFile.setProgramCounter(
            RegisterFile.getProgramCounter()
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
      RegisterFile.setProgramCounter(targetAddress);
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
      RegisterFile.updateRegister(register, RegisterFile.getProgramCounter() +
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

}




