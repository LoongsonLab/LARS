package lars.loongarch.hardware;

import java.util.Observer;

import lars.Globals;
import lars.assembler.SymbolTable;
import lars.loongarch.instructions.Instruction;
import lars.util.Binary;

/*
Copyright (c) 2003-2008,  Pete Sanderson and Kenneth Vollmar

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
 * Represents the collection of LoongArch registers.
 * 
 * @author Jason Bumgarner, Jason Shrewsbury
 * @version June 2003
 **/

public class RegisterFile {

   public static final int STACK_POINTER_REGISTER = 3;
   public static final int REGISTER_NUM = 32;

   private static Register[] regFile = { new Register("$zero", 0, 0), new Register("$ra", 1, 0),
         new Register("$tp", 2, 0),
         new Register("$sp", STACK_POINTER_REGISTER, Memory.stackPointer),
         new Register("$a0", 4, 0), new Register("$a1", 5, 0),
         // new Register("$v0", 4, 0),new Register("$v1", 5, 0),

         new Register("$a2", 6, 0), new Register("$a3", 7, 0),
         new Register("$a4", 8, 0), new Register("$a5", 9, 0),
         new Register("$a6", 10, 0), new Register("$a7", 11, 0),
         new Register("$t0", 12, 0), new Register("$t1", 13, 0),
         new Register("$t2", 14, 0), new Register("$t3", 15, 0),
         new Register("$t4", 16, 0), new Register("$t5", 17, 0),
         new Register("$t6", 18, 0), new Register("$t7", 19, 0),
         new Register("$t8", 20, 0),
         new Register("$x", 21, 0),
         new Register("$fp", 22, 0),

         new Register("$s0", 23, 0), new Register("$s1", 24, 0),
         new Register("$s2", 25, 0), new Register("$s3", 26, 0),
         new Register("$s4", 27, 0), new Register("$s5", 28, 0),
         new Register("$s6", 29, 0), new Register("$s7", 30, 0),
         new Register("$s8", 31, 0),

         new Register("_ERROR_CONDITION_", -1, 0),
         new Register("$v0", 33, 0),
         new Register("$v1", 34, 0),

   };

   private static Register programCounter = new Register("pc", 32, Memory.textBaseAddress);
   private static Register stableCounterHigh = new Register("StableCounter", 35, 0);
   private static Register stableCounterLow = new Register("StableCounter", 36, 0);
   // private static Register v0 = new Register("$v0", 33, 0);// this is an
   // internal register with arbitrary number
   // private static Register v1 = new Register("$v1", 34, 0);// this is an
   // internal register with arbitrary number

   /**
    * Method for displaying the register values for debugging.
    **/

   public static void showRegisters() {
      for (int i = 0; i < regFile.length; i++) {
         System.out.println("Name: " + regFile[i].getName());
         System.out.println("Number: " + regFile[i].getNumber());
         System.out.println("Value: " + regFile[i].getValue());
         System.out.println("");
      }
   }

   /**
    * This method updates the register value who's number is num. Also handles the
    * lo and hi registers
    * 
    * @param num Register to set the value of.
    * @param val The desired value for the register.
    **/

   public static long updateRegister(int num, long val) {
      long old = 0;
      if (num == 0) {
         // System.out.println("You can not change the value of the zero register.");
      } else {
         for (int i = 0; i < REGISTER_NUM; i++) {
            if (regFile[i].getNumber() == num) {
               old = (Globals.getSettings().getBackSteppingEnabled())
                     ? Globals.program.getBackStepper().addRegisterFileRestore(num, regFile[i].setValue(val))
                     : regFile[i].setValue(val);
               break;
            }
         }
      }
      if (num == 33) {// updates the $v0 register
         old = (Globals.getSettings().getBackSteppingEnabled())
               ? Globals.program.getBackStepper().addRegisterFileRestore(num, regFile[4].setValue(val))
               : regFile[4].setValue(val);
      } else if (num == 34) {// updates the $v1 register
         old = (Globals.getSettings().getBackSteppingEnabled())
               ? Globals.program.getBackStepper().addRegisterFileRestore(num, regFile[5].setValue(val))
               : regFile[5].setValue(val);
      } else if (num == 35) {// updates the $v1 register
         old = (Globals.getSettings().getBackSteppingEnabled())
               ? Globals.program.getBackStepper().addRegisterFileRestore(num,  stableCounterHigh.setValue(val))
               : stableCounterHigh.setValue(val);
      } else if (num == 36) {// updates the $v1 register
         old = (Globals.getSettings().getBackSteppingEnabled())
               ? Globals.program.getBackStepper().addRegisterFileRestore(num, stableCounterLow.setValue(val))
               : stableCounterLow.setValue(val);
      }

      return old;
   }

   /**
    * Sets the value of the register given to the value given.
    * 
    * @param reg Name of register to set the value of.
    * @param val The desired value for the register.
    **/

   public static void updateRegister(String reg, int val) {
      if (reg.equals("zero")) {
         // System.out.println("You can not change the value of the zero register.");
      } else {
         for (int i = 0; i < regFile.length; i++) {
            if (regFile[i].getName().equals(reg)) {
               updateRegister(i, val);
               break;
            }
         }
      }

   }

   /**
    * Returns the value of the register who's number is num.
    * 
    * @param num The register number.
    * @return The value of the given register.
    **/

   public static long getValue(int num) {
      if (num == 33) {
         return regFile[4].getValue();
      } else if (num == 34) {
         return regFile[5].getValue();
      } else
         return regFile[num].getValue();

   }

   /**
    * For getting the number representation of the register.
    * 
    * @param n The string formatted register name to look for.
    * @return The number of the register represented by the string
    *         or -1 if no match.
    **/

   public static int getNumber(String n) {
      int j = -1;
      // LoongArch $r0-$r31 与编号 0-31 一一对应
      if (n != null && n.length() >= 3 && n.startsWith("$r")) {
         try {
            int num = Binary.stringToInt(n.substring(2));
            if (num >= 0 && num < REGISTER_NUM) return num;
         } catch (NumberFormatException ignored) { }
      }
      for (int i = 0; i < REGISTER_NUM; i++) {
         if (regFile[i].getName().equals(n)) {
            j = regFile[i].getNumber();
            break;
         }
      }
      if (regFile[33].getName().equals(n)) {
         j = 4;
      } else if (regFile[34].getName().equals(n)) {
         j = 5;
      }
      return j;
   }

   /**
    * For returning the set of registers.
    * 
    * @return The set of registers.
    **/

   public static Register[] getRegisters() {
      return regFile;
   }

   /**
    * Get register object corresponding to given name. If no match, return null.
    * 
    * @param Rname The register name, either in $0 or $zero format.
    * @return The register object,or null if not found.
    **/

   public static Register getUserRegister(String Rname) {
      Register reg = null;
      if (Rname != null && Rname.charAt(0) == '$') {
         try {
            // check for register number 0-31 (e.g. $0, $31)
            reg = regFile[Binary.stringToInt(Rname.substring(1))]; // KENV 1/6/05
         } catch (Exception e1) {
            // LoongArch $r0-$r31: 与编号 0-31 对应，映射到同一组通用寄存器
            if (Rname.length() >= 3 && Rname.startsWith("$r")) {
               try {
                  int num = Binary.stringToInt(Rname.substring(2));
                  if (num >= 0 && num < REGISTER_NUM) {
                     reg = regFile[num];
                  }
               } catch (Exception ignored) { }
            }
            if (reg == null) {
               // check for register mnemonic $zero thru $ra
               for (int i = 0; i < regFile.length; i++) {
                  if (Rname.equals(regFile[i].getName())) {
                     reg = regFile[i];
                     break;
                  }
               }
            }
         }
      }
      return reg;
   }

   /**
    * For initializing the Program Counter. Do not use this to implement jumps and
    * branches, as it will NOT record a backstep entry with the restore value.
    * If you need backstepping capability, use setProgramCounter instead.
    * 
    * @param value The value to set the Program Counter to.
    **/

   public static void initializeProgramCounter(long value) {
      programCounter.setValue(value);
   }

   /**
    * Will initialize the Program Counter to either the default reset value, or the
    * address
    * associated with source program global label "main", if it exists as a text
    * segment label
    * and the global setting is set.
    * 
    * @param startAtMain If true, will set program counter to address of statement
    *                    labeled
    *                    'main' (or other defined start label) if defined. If not
    *                    defined, or if parameter false,
    *                    will set program counter to default reset value.
    **/

   public static void initializeProgramCounter(boolean startAtMain) {
      long mainAddr = Globals.symbolTable.getAddress(SymbolTable.getStartLabel());
      if (startAtMain && mainAddr != SymbolTable.NOT_FOUND
            && (Memory.inTextSegment(mainAddr) || Memory.inKernelTextSegment(mainAddr))) {
         initializeProgramCounter(mainAddr);
      } else {
         initializeProgramCounter(programCounter.getResetValue());
      }
   }

   /**
    * For setting the Program Counter. Note that ordinary PC update should be done
    * using
    * incrementPC() method. Use this only when processing jumps and branches.
    * 
    * @param value The value to set the Program Counter to.
    * @return previous PC value
    **/

   public static long setProgramCounter(long value) {
      long old = programCounter.getValue();
      programCounter.setValue(value);
      if (Globals.getSettings().getBackSteppingEnabled()) {
         Globals.program.getBackStepper().addPCRestore(old);
      }
      return old;
   }

   /**
    * For returning the program counters value.
    * 
    * @return The program counters value as an int.
    **/

   public static long getProgramCounter() {
      return programCounter.getValue();
   }

   /**
    * Returns Register object for program counter. Use with caution.
    * 
    * @return program counter's Register object.
    */
   public static Register getProgramCounterRegister() {
      return programCounter;
   }

   public static Register getStableCounterHighRegister() {
      return stableCounterHigh;
   }

   public static Register getStableCounterLowRegister() {
      return stableCounterLow;
   }

   /**
    * For returning the program counter's initial (reset) value.
    * 
    * @return The program counter's initial value
    **/

   public static long getInitialProgramCounter() {
      return programCounter.getResetValue();
   }

   /**
    * Method to reinitialize the values of the registers.
    * <b>NOTE:</b> Should <i>not</i> be called from command-mode LARS because this
    * this method uses global settings from the registry. Command-mode must operate
    * using only the command switches, not registry settings. It can be called
    * from tools running stand-alone, and this is done in
    * <code>AbstractLarsToolAndApplication</code>.
    **/

   public static void resetRegisters() {
      for (int i = 0; i < REGISTER_NUM; i++) {
         regFile[i].resetValue();
      }
      initializeProgramCounter(Globals.getSettings().getStartAtMain());// replaces "programCounter.resetValue()", DPS
                                                                       // 3/3/09
      stableCounterHigh.resetValue();
      stableCounterLow.resetValue();
   }

   /**
    * Method to increment the Program counter in the general case (not a jump or
    * branch).
    **/

   public static void incrementPC() {
      programCounter.setValue(programCounter.getValue() + Instruction.INSTRUCTION_LENGTH);
   }

   /**
    * Each individual register is a separate object and Observable. This handy
    * method
    * will add the given Observer to each one. Currently does not apply to Program
    * Counter.
    */
   public static void addRegistersObserver(Observer observer) {
      for (int i = 0; i < REGISTER_NUM; i++) {
         regFile[i].addObserver(observer);
      }
      // hi.addObserver(observer);
      // lo.addObserver(observer);
   }

   /**
    * Each individual register is a separate object and Observable. This handy
    * method
    * will delete the given Observer from each one. Currently does not apply to
    * Program
    * Counter.
    */
   public static void deleteRegistersObserver(Observer observer) {
      for (int i = 0; i < REGISTER_NUM; i++) {
         regFile[i].deleteObserver(observer);
      }
      // hi.deleteObserver(observer);
      // lo.deleteObserver(observer);
   }
}
