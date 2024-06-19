package lars.simulator;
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

	//Float Exception
	public static final int INEXACT=1<<24;
	public static final int UNDERFLOW=1<<25;
	public static final int OVERFLOW=1<<26;
	public static final int DIVISION_BY_ZERO=1<<27;
	public static final int INVALID_OPERATION=1<<28;

	//Round Off mode
	public static final int ROUND_TIES_TO_EVEN=0;
	public static final int ROUND_TOWARD_ZERO=1;
	public static final int ROUND_TOWARDS_POSITIVE=2;
	public static final int ROUND_TOWARDS_NEGATIVE=3;


	
	/**
	 *  Given LoongArch exception ecode code
	 *  set Exception Level bit in ESTAT register.
	 *
	 *  @param ecode The cause code (see Exceptions for a list)
	 */

	//ESUBCODE=0; 运行时异常所使用的更新寄存器方法
	public static void setRegisters(int ecode,int EsubCode) {
	  // When exception occurred, PC had already been incremented so need to subtract 4 here.
	  Coprocessor0.updateRegister(Coprocessor0.ERA, RegisterFile.getProgramCounter()-Instruction.INSTRUCTION_LENGTH);
	  // Set EXL (Exception Level) bit, bit position 1, in ESTAT register to 1.
	  //Coprocessor0.updateRegister(Coprocessor0.ESTAT, Binary.setBit(Coprocessor0.getValue(Coprocessor0.ESTAT), Coprocessor0.EXCEPTION_LEVEL));
	  //6 7 8 9 10 21
		//对于非浮点异常的处理
		  //更新0位
		  Coprocessor0.updateRegister(Coprocessor0.ESTAT, 0);
		  Coprocessor0.updateRegister(Coprocessor0.ESTAT, (Coprocessor0.getValue(Coprocessor0.ESTAT) | 0b10));
		  //更新ecode
		  Coprocessor0.updateRegister(Coprocessor0.ESTAT, (Coprocessor0.getValue(Coprocessor0.ESTAT)) | (ecode << 16));
		  Coprocessor0.updateRegister(Coprocessor0.ESTAT, (Coprocessor0.getValue(Coprocessor0.ESTAT)) | (EsubCode << 22));
	}

	/**
	 *  Given LoongArch exception cause code and bad address, place the bad address into BADV
	 *  register ($8) then call overloaded setRegisters with the cause code to do the rest.
	 *
	 *  @param ecode The cause code (see Exceptions for a list). Should be address exception.
	 *  @param addr The address that caused the exception.
	 */	
/*	public static void setRegisters(int cause, int addr) {
	  Coprocessor0.updateRegister(Coprocessor0.BADV,addr);
	  setRegisters(cause);
	}*/

	//地址异常所使用的更新方法
	public static void setRegisters(int ecode, int addr,int EsubCode) {
		Coprocessor0.updateRegister(Coprocessor0.BADV,addr);
		setRegisters(ecode,EsubCode);
	}

	/**
	 * Floating CSR
	 * @param exception	floating exception type
	 * @param roundoffMode round off mode( ROUND_TIES_TO_EVEN / ROUND_TOWARD_ZERO / ROUND_TOWARDS_POSITIVE / ROUND_TOWARDS_NEGATIVE)
	 */

	public static void setFloatingRegister(int exception,int roundoffMode){
		//Enables更新
		Coprocessor0.updateRegister(Coprocessor0.FCSR1,exception>>24);
		//Cause Flags更新
		// Flags 的具体记录功能尚未实现
		Coprocessor0.updateRegister(Coprocessor0.FCSR2,exception+Coprocessor0.getValue(Coprocessor0.FCSR2)&0x001F0000);
		//写入模式更新
		Coprocessor0.updateRegister(Coprocessor0.FCSR3,roundoffMode<<8);
	}

	/**
	 * To determine trap or not
	 * @param exception flaoting exception type
	 * @return what exception trap
	 */

	//判断是否进行trap in

	//首先要收集指令中的例外产生->然后根据例外产生来判断哪些例外需要进行中断->然后进行中断或不中断
	public static int isFloatingTrapIn(int[] exception){
		for (int i = 0; i <exception.length ; i++) {
			//if enable
			if(((exception[i]>>24)&(Coprocessor0.getValue(Coprocessor0.FCSR0)))==1){
				return exception[i];
				//然后出去就进行陷入
			}
			//if disable
			//即更新flags 和 cause并且根据读写的内容进行内容保存
			//更新只对 1 2 3 进行 0 只做读取
			Coprocessor0.updateRegister(Coprocessor0.FCSR2,exception[i]+(exception[i]>>8)|Coprocessor0.getValue(Coprocessor0.FCSR0));
		}
		return -1;
	}




	/**
	 * Unless stated otherwise, if the rounded result of an operation is inexact—that is, it differs from what would
	 * have been computed were both exponent range and precision unbounded—then the inexact exception shall
	 * be signaled. The rounded or overflowed result shall be delivered to the destination
	 * @param f1 the float algorithm result
	 * @param f2 the true result (trans to BigDecimal and to do the algorithm)
	 * @return isInexact
	 */
	//非精确判断
	public static boolean isInexact(BigDecimal f1,BigDecimal f2){
		return f1.compareTo(f2)!=0;
	}


	/**
	 * a) roundTiesToEven and roundTiesToAway carry all overflows to ∞ with the sign of the intermediate
	 * result.
	 * b) roundTowardZero carries all overflows to the format’s largest finite number with the sign of the
	 * intermediate result.
	 * c) roundTowardNegative carries positive overflows to the format’s largest finite number, and carries
	 * negative overflows to −∞.
	 * @param f the number to check if overflow
	 * @return isOverflow
	 */

	//上溢出判断
	public static boolean isOverflowFloat(float f){
		return f==Float.NEGATIVE_INFINITY | f==Float.POSITIVE_INFINITY;
	}

	public static boolean isOverflowDouble(double d){
		return d==Double.NEGATIVE_INFINITY | d==Double.POSITIVE_INFINITY;
	}


	/** divide by zero
	 * ― For division, when the divisor is zero and the dividend is a finite non-zero number, the sign of the
	 * infinity is the exclusive OR of the operands’ signs (see 6.3).
	 * ― For logB(0) when logBFormat is a floating-point format, the sign of the infinity is minus (−∞)
	 */

	public static boolean isDivisionByZero(double divisor){
		return divisor==0;
	}


	//下溢出判断


	/**
	非法操作判断
	(a) any general-computational or signaling-computational operation on a signaling NaN (see 6.2),
	except for some conversions (see 5.12)
	(b) multiplication: multiplication(0, ∞) or multiplication(∞, 0)
	(c) fusedMultiplyAdd: fusedMultiplyAdd(0, ∞, c) or fusedMultiplyAdd(∞, 0, c) unless c is a quiet
	NaN; if c is a quiet NaN then it is implementation defined whether the invalid operation exception
	is signaled
	(d) addition or subtraction or fusedMultiplyAdd: magnitude subtraction of infinities, such as:
	addition(+∞, −∞)
	(e) division: division(0, 0) or division(∞, ∞)
	(f) remainder: remainder(x, y), when y is zero or x is infinite and neither is NaN
	(g) squareRoot if the operand is less than zero
	(h) quantize when the result does not fit in the destination format or when one operand is finite and the
	other is infinite
	 */

	//判断NAN是静默的还是非静默的
	public static boolean isFloatSNaN(float f){
		return Float.isNaN(f)&((Float.floatToIntBits(f)>>22)&1)==1;
	}

	public static boolean isFloatQNaN(float f){
		return Float.isNaN(f)&((Float.floatToIntBits(f)>>22)&1)==0;
	}

	public static boolean isDoubleSNaN(double f){
		return Double.isNaN(f)&((Double.doubleToRawLongBits(f)>>51)&1)==1;
	}

	public static boolean isDoubleQNaN(double f){
		return Double.isNaN(f)&((Double.doubleToRawLongBits(f)>>51)&1)==0;
	}

	//判断正负无穷直接调用库函数即可



	//例外处理

}  // Exceptions


