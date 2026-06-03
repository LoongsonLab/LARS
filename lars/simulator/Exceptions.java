package lars.simulator;
import lars.Globals;
import lars.Quadruple;
import lars.loongarch.hardware.*;
import lars.loongarch.instructions.*;

import java.math.BigDecimal;

/*
Copyright (c) 2003-2006,  Pete Sanderson and Kenneth Vollmar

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
 * Represents an error/interrupt that occurs during execution (simulation).
 * @author Pete Sanderson
 * @version August 2005
 **/

public class Exceptions {
   /** The exception number is stored in coprocessor 0 cause register ($13)
	* Note: the codes for External Interrupts have been modified from LoongArch
	*       specs in order to encode two pieces of information.  According
	*       to spec, there is one External Interrupt code, 0.  But then 
	*       how to distinguish keyboard interrupt from display interrupt?
	*       The Cause register has Interupt Pending bits that can be set.
	*       Bit 8 represents keyboard, bit 9 represents display.  Those
	*       bits are included into this code, but shifted right two positions
	*       since the interrupt code will be shifted left two positions
	*       for inserting cause code into bit positions 2-6 in Cause register. 
	*       DPS 23 July 2008.
	 */
   public static final int EXTERNAL_INTERRUPT_KEYBOARD = 0x00000040; // see comment above.
   public static final int EXTERNAL_INTERRUPT_DISPLAY  = 0x00000080; // see comment above.
/*	public static final int ADDRESS_EXCEPTION_LOAD = 4;
	public static final int ADDRESS_EXCEPTION_STORE = 5;
	public static final int SYSCALL_EXCEPTION = 8;
	public static final int BREAKPOINT_EXCEPTION = 9;
	public static final int RESERVED_INSTRUCTION_EXCEPTION = 10;
	public static final int ARITHMETIC_OVERFLOW_EXCEPTION = 12;
	public static final int TRAP_EXCEPTION = 13;
	*//* the following are from SPIM *//*
	public static final int DIVIDE_BY_ZERO_EXCEPTION = 15;
	public static final int FLOATING_POINT_OVERFLOW = 16;
	public static final int FLOATING_POINT_UNDERFLOW = 17;*/

	//LoongArch Ecode
	public static final int INTERRUPT=0X0;
	public static final int PAGE_INTERRUPT_LOAD=0x1;
	public static final int PAGE_INTERRUPT_STORE=0x2;
	public static final int PAGE_INTERRUPT_FETCH=0x3;
	public static final int PAGE_INTERRUPT_MODIFY=0x4;
	public static final int PAGE_PLV_INTERRUPT=0x7;
	public static final int ADDRESS_EXCEPTION_FETCH=0x8;
	public static final int ADDRESS_EXCEPTION_MEMORY=0x8;
	public static final int ALIGN_EXCEPTION=0x9;
	public static final int SYSCALL_EXCEPTION=0xb;
	public static final int BREAKPOINT_EXCEPTION = 0xc;
	public static final int INSTRUCTION_NOT_EXIST=0xd;
	public static final int INSTRUCTION_PLV_EXCEPTION=0xe;
	public static final int FLOATING_POINT_DISABLE=0xf;
	public static final int FLOATING_POINT_EXCEPTION=0x12;
	public static final int TLB_REWRITE_EXCEPTION=0x3f;

	//LoongArch ESubCode
	public static final int E_SUB_CODE_0=0;
	public static final int E_SUB_CODE_1=1;



	
	/**
	 *  Given LoongArch exception ecode code
	 *  set Exception Level bit in ESTAT register.
	 *
	 *  @param ecode The cause code (see Exceptions for a list)
	 *  @param EsubCode The exception sub code
	 */
	public static void setRegisters(int ecode, int EsubCode) {
	  // 获取PC（兼容32位和64位）
	  long pc = getProgramCounterLong();

	  // When exception occurred, PC had already been incremented so need to subtract 4 here.
	  Coprocessor0.updateRegister(Coprocessor0.ERA, pc - Instruction.INSTRUCTION_LENGTH);
	  
	  // 更新ESTAT寄存器
		  Coprocessor0.updateRegister(Coprocessor0.ESTAT, 0);
		  Coprocessor0.updateRegister(Coprocessor0.ESTAT, (Coprocessor0.getValue(Coprocessor0.ESTAT) | 0b10));
	  
	  // 设置Ecode (位16-21)
	  Coprocessor0.updateRegister(Coprocessor0.ESTAT, (Coprocessor0.getValue(Coprocessor0.ESTAT)) | ((long)ecode << 16));
	  
	  // 设置EsubCode (位22-30)
	  Coprocessor0.updateRegister(Coprocessor0.ESTAT, (Coprocessor0.getValue(Coprocessor0.ESTAT)) | ((long)EsubCode << 22));
	}

	/**
	 *  Given LoongArch exception cause code and bad address, place the bad address into BADV
	 *  register ($7) then call overloaded setRegisters with the cause code to do the rest.
	 *
	 *  @param ecode The cause code (see Exceptions for a list). Should be address exception.
	 *  @param addr The address that caused the exception (64位地址).
	 *  @param EsubCode The exception sub code
	 */	
	public static void setRegisters(int ecode, long addr, int EsubCode) {
		// BADV存储完整的64位地址
		Coprocessor0.updateRegister(Coprocessor0.BADV, addr);
		setRegisters(ecode, EsubCode);
	}
	
	/**
	 * 获取PC（兼容32位和64位模式）
	 * @return 64位PC值
	 */
	private static long getProgramCounterLong() {
		if (Globals.is64BitMode()) {
			// 64位模式：直接返回64位PC
			return RegisterFile64.getProgramCounterLong();
		} else {
			// 32位模式：将32位PC扩展为64位
			return (long)RegisterFile64.getProgramCounter() & 0xFFFFFFFFL;
		}
	}


}  // Exceptions


