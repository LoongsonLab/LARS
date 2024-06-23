package lars.simulator;

import lars.Quadruple;
import lars.loongarch.hardware.Coprocessor0;


/**
 * The FloatingException is provided some methods to check the exception
 * and give the sign to decide which exception to trap in.
 * <p>
 * If not trap in , this class with provide some methods to solve the exception.
 * such as round off mode .
 */

/*
    指令对浮点例外的处理：
    1.将浮点数转换为精度更高的quadruple四精度浮点数
    2.利用四精度浮点数进行浮点运算
    3.根据浮点运算后的中间结果，以及步骤2中的操作来判断例外
    4.若不存在例外，则指令结束
    5.若存在例外，判断哪些例外使能了
    6.若存在例外使能，则直接陷入使能例外
    7.若不存在例外使能，则根据例外对数据进行舍入写入
 */

public class FloatingException {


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


    public static final int QUADRUPLE_EXPONENT_BIAS=0x3FFF;
    public static final int DOUBLE_EXPONENT_BIAS=0x3FF;
    public static final int FLOAT_EXPONENT_BIAS=0x7F;

    public static final long QUADRUPLE_SIGN_MASK=    0x8000000000000000L;
    public static final long QUADRUPLE_EXPONENT_MASK=0x7FFF000000000000L;
    public static final long QUADRUPLE_MANTHI_MASK=  0x0000FFFFFFFFFFFFL;
    public static final long QUADRUPLE_MANTLO_MASK=  0xFFFFFFFFFFFFFFFFL;

    public static final long DOUBLE_EXPONENT_MASK=   0x7FF0000000000000L;

    public static final int FLOAT_SIGN_MASK = 0x80000000;
    public static final int FLOAT_EXPONENT_MASK = 0x7F100000;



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

    //计算的时候先转换成相应的高精度进行计算->计算完后将对应的高精度值进行取舍->将取舍后的值再次转换为高精度
    // 和原来的值进行比较，得到精确度


    /**
     * Unless stated otherwise, if the rounded result of an operation is inexact—that is, it differs from what would
     * have been computed were both exponent range and precision unbounded—then the inexact exception shall
     * be signaled. The rounded or overflowed result shall be delivered to the destination
     * @param f1 the float algorithm result
     * @param f2 the true result (trans to BigDecimal and to do the algorithm)
     * @return isInexact
     */
    //非精确判断
    public static boolean isInexact(Quadruple f1, Quadruple f2){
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


    //下溢出判断(规格化下溢)
    //只要得到的数据在规格化外，而不为零，那就是规格化下溢出
    public static boolean isUnderflowFloat(Quadruple intermediateResult){
        return intermediateResult.compareTo(new Quadruple(Float.MIN_NORMAL)) < 0;
    }

    public static boolean isUnderflowDouble(Quadruple intermediateResult){
        return intermediateResult.compareTo(new Quadruple(Double.MIN_NORMAL)) < 0;
    }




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



    //round off mode
    //double 有52位尾数
    //manthi有48位尾数 那在mantlo取4位即可
    //舍入必是对规格化数进行的

    //如果数据下溢，则不进行舍入
    //数据下溢
    /**
     * round down
     * @param intermediateResult the intermediate result
     * @return the round off result
     */

    Double roundDownDouble(Quadruple intermediateResult){

        long[] intermediateResultLongs=intermediateResult.toIeee754Longs();
        long result=0;
        //signed
        result=intermediateResultLongs[0]&QUADRUPLE_SIGN_MASK;
        //exp
        long exp=((intermediateResultLongs[0]&QUADRUPLE_EXPONENT_MASK)>>48);
        exp=exp-QUADRUPLE_EXPONENT_BIAS;
        //如果指数太大，超出了范围，就上溢了
        if(exp>=(1<<11)){
            if(result==0){
                return Double.POSITIVE_INFINITY;
            }
            return Double.NEGATIVE_INFINITY;
        }
        //非规格化
        //四精度 2^-1023 * 1.x
        //双精度 2^-1022 * 0.1x
        exp=((exp+DOUBLE_EXPONENT_BIAS)<<52)&DOUBLE_EXPONENT_MASK;
        result+=exp;
        //mant
        long mant=((intermediateResultLongs[0]&QUADRUPLE_MANTHI_MASK)<<4)+intermediateResultLongs[1]>>(64-4);
        result+=mant;
        return Double.longBitsToDouble(result);
    }

    Float roundDownFloat(Quadruple intermediateResult){
        long[] intermediateResultLongs=intermediateResult.toIeee754Longs();
        int result=0;
        //signed
        result=intermediateResult.isNegative()?FLOAT_SIGN_MASK:0;
        //exp
        int exp=(int)((intermediateResultLongs[0]&QUADRUPLE_EXPONENT_MASK)>>48);
        exp=exp-FLOAT_EXPONENT_BIAS;
        //如果指数太大，超出了范围，就上溢了
        if(exp>=(1<<8)){
            if(result==0){
                return Float.POSITIVE_INFINITY;
            }
            return Float.NEGATIVE_INFINITY;
        }
        exp=(exp<<23)&FLOAT_EXPONENT_MASK;
        result+=exp;
        //mant
        int mant= (int) ((intermediateResultLongs[0]&QUADRUPLE_MANTHI_MASK)>>(48-23));
        result+=mant;
        return Float.intBitsToFloat(result);
    }

    /**
     * round off to even
     * @param intermediateResult the intermediate result
     * @return the round off result
     */

    Double roundTiesToEvenDouble(Quadruple intermediateResult){
        Double result= roundDownDouble(intermediateResult);
        if (Double.isNaN(result)|Double.isInfinite(result))
            return result;

        if((intermediateResult.toIeee754Longs()[1]&0x0800000000000000L)==0){
            return result;
        }
        else{
            return result+Double.MIN_NORMAL;
        }
    }

    //23 位 16+23 0x0000 0000 01
    Float roundTiesToEvenFloat(Quadruple intermediateResult){
        Float result=roundDownFloat(intermediateResult);
        if(Float.isNaN(result)|Float.isInfinite(result))
            return result;

        if((intermediateResult.toIeee754Longs()[0]&0x0000000001000000L)==0){
            return result;
        }
        else{
            return result+Float.MIN_NORMAL;
        }

    }

    /**
     *  round off toward zero
     * @param intermediateResult the intermediate result
     * @return the round off result
     */

    Double roundTowardZeroDouble(Quadruple intermediateResult){
        return roundDownDouble(intermediateResult);
    }

    Float roundTowardZeroFloat(Quadruple intermediateResult){
        return roundDownFloat(intermediateResult);
    }

    /**
     * round off toward positive
     * @param intermediateResult the intermediate result
     * @return the round off result
     */

    Double roundTowardPositiveDouble(Quadruple intermediateResult){
        Double result= roundDownDouble(intermediateResult);
        if (Double.isNaN(result)|Double.isInfinite(result))
            return result;
        //如果是负数直接截尾
        if(intermediateResult.isNegative()){
            return result;
        }
        //正数进一
        else{
            return result+Double.MIN_NORMAL;
        }
    }

    Float roundTowardPositiveFloat(Quadruple intermediateResult){
        Float result=roundDownFloat(intermediateResult);
        if(Float.isNaN(result)|Float.isInfinite(result))
            return result;

        if(intermediateResult.isNegative()){
            return result;
        }
        else{
            return result+Float.MIN_NORMAL;
        }
    }

    /**
     * round off toward negative
     * @param intermediateResult the intermediate result
     * @return the round off result
     */

    Double roundTowardNegativeDouble(Quadruple intermediateResult){
        Double result= roundDownDouble(intermediateResult);
        if (Double.isNaN(result)|Double.isInfinite(result))
            return result;

        //如果是正数直接截尾
        if(!intermediateResult.isNegative()){
            return result;
        }
        //负数进一
        else{
            return result+Double.MIN_NORMAL;
        }
    }

    Float roundTowardNegativeFloat(Quadruple intermediateResult){
        Float result=roundDownFloat(intermediateResult);
        if(Float.isNaN(result)|Float.isInfinite(result))
            return result;

        if(!intermediateResult.isNegative()){
            return result;
        }
        else{
            return result+Float.MIN_NORMAL;
        }
    }

}
