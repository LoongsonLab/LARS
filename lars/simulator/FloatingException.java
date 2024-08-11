package lars.simulator;

import lars.Quadruple;
import lars.loongarch.hardware.Coprocessor0;

import java.util.ArrayList;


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

    public static final long QUADRUPLE_SIGN_MASK=    0x8000_0000_0000_0000L;
    public static final long QUADRUPLE_EXPONENT_MASK=0x7FFF_0000_0000_0000L;
    public static final long QUADRUPLE_MANTHI_MASK=  0x0000_FFFF_FFFFF_FFFL;
    public static final long QUADRUPLE_MANTLO_MASK=  0xFFFF_FFFF_FFFFF_FFFL;
    public static final int QUADRUPLE_EXPONENT_BIAS= 0x3FFF;

    public static final long DOUBLE_SIGN_MASK=       0x8000_0000_0000_0000L;
    public static final long DOUBLE_EXPONENT_MASK=   0x7FF0_0000_0000_0000L;
    public static final int DOUBLE_EXPONENT_BIAS=    0x3FF;
    public static final long DOUBLE_MANT_MASK=       0x000F_FFFF_FFFF_FFFFL;

    public static final int FLOAT_SIGN_MASK = 0x8000_0000;
    public static final int FLOAT_EXPONENT_MASK = 0x7F80_0000;
    public static final int FLOAT_EXPONENT_BIAS=0x7F;
    public static final int FLOAT_MANT_MASK= 0x007F_FFFF;

    public static final int FLOAT_SUBNORMAL_ROUND_OFF_NUMBER = 0x0000_0001;
    public static final long DOUBLE_SUBNORMAL_ROUND_OFF_NUMBER=0x0000_0000_0000_0001L;



    /**
     * Floating CSR
     * @param exception	floating exception type
     * @param roundoffMode round off mode( ROUND_TIES_TO_EVEN / ROUND_TOWARD_ZERO / ROUND_TOWARDS_POSITIVE / ROUND_TOWARDS_NEGATIVE)
     */

    public static void setFloatingRegister(int exception,int roundoffMode){
        //Enables更新
        Coprocessor0.updateRegister(Coprocessor0.FCSR1,exception>>24);
        //Cause Flags更新
        Coprocessor0.updateRegister(Coprocessor0.FCSR2,exception+Coprocessor0.getValue(Coprocessor0.FCSR2)&0x001F_0000);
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
    public static int isFloatingTrapIn(ArrayList<Integer> exception){
        for (int i = 0; i <exception.size() ; i++) {
            //if enable
            if(((exception.get(i)>>24)&(Coprocessor0.getValue(Coprocessor0.FCSR0)))!=0){
                return exception.get(i);
                //然后出去就进行陷入
            }
            //if disable
            //即更新flags 和 cause并且根据读写的内容进行内容保存
            //更新只对 1 2 3 进行 0 只做读取
            Coprocessor0.updateRegister(Coprocessor0.FCSR2,exception.get(i)+(exception.get(i)>>8)|Coprocessor0.getValue(Coprocessor0.FCSR0));
        }

        return -1;
    }

    public static String getExceptionMessage(int exception){

        switch (exception){
            case INEXACT -> {
                return "arithmetic not exact.";
            }
            case UNDERFLOW -> {
                return "arithmetic underflow.";
            }
            case OVERFLOW -> {
                return "arithmetic overflow.";
            }
            case DIVISION_BY_ZERO -> {
                return "the divisor can not be zero.";
            }
            case INVALID_OPERATION -> {
                return "invalid operation.";
            }
        }
        return "a except exception.";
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
     * @param intermediateResult the number to check if overflow
     * @return isOverflow
     */

    //上溢出判断
    public static boolean isOverflowFloat(Quadruple intermediateResult){
        return intermediateResult.abs().compareTo(new Quadruple(Float.MAX_VALUE))>0;
    }

    public static boolean isOverflowDouble(Quadruple intermediateResult){
        return intermediateResult.abs().compareTo(new Quadruple(Double.MAX_VALUE))>0;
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
        return  !intermediateResult.isZero() && intermediateResult.abs().compareTo(new Quadruple(Float.MIN_NORMAL)) < 0;
    }

    public static boolean isUnderflowDouble(Quadruple intermediateResult){
        return !intermediateResult.isZero() && intermediateResult.abs().compareTo(new Quadruple(Double.MIN_NORMAL)) < 0;

    }

    //判断是规格化是非规格化
    public static boolean isSubNormal(double d){
        if(Double.isNaN(d)|| Double.isInfinite(d)){
            return false;
        }
        return d<Double.MIN_NORMAL && d>(-Double.MIN_NORMAL) && d!=0;
    }

    public static boolean isSubNormal(float f){
        if(Float.isNaN(f)|| Float.isInfinite(f)){
            return false;
        }
        return f<Float.MIN_NORMAL && f>(-Float.MIN_NORMAL) && f!=0;
    }

    /**
     *非法操作判断
     * <p>
     *(a) any general-computational or signaling-computational operation on a signaling NaN (see 6.2),
     *except for some conversions (see 5.12)
     * <p>
     *(b) multiplication: multiplication(0, ∞) or multiplication(∞, 0)
     * <p>
     *(c) fusedMultiplyAdd: fusedMultiplyAdd(0, ∞, c) or fusedMultiplyAdd(∞, 0, c) unless c is a quiet
     *NaN; if c is a quiet NaN then it is implementation defined whether the invalid operation exception
     *is signaled
     * <p>
     *(d) addition or subtraction or fusedMultiplyAdd: magnitude subtraction of infinities, such as:
     *addition(+∞, −∞)
     * <p>
     *(e) division: division(0, 0) or division(∞, ∞)
     * <p>
     *(f) remainder: remainder(x, y), when y is zero or x is infinite and neither is NaN
     *(g) squareRoot if the operand is less than zero
     * <p>
     *(h) quantize when the result does not fit in the destination format or when one operand is finite and the
     *other is infinite
     */

    //按理来说程序不会无缘无故提供一个sNan
    //判断NAN是静默的还是非静默的
    //Sign NaN
    public static boolean isSNaN(int f){
        return Float.isNaN(Float.intBitsToFloat(f))&&((f>>22)&1)==0;
    }

    public static boolean isQNaN(int f){
        return Float.isNaN(Float.intBitsToFloat(f))&&((f>>22)&1)==1;
    }

    public static boolean isSNaN(long f){
        return Double.isNaN(Double.longBitsToDouble(f))&((f>>51)&1)==0;
    }

    public static boolean isQNaN(long f){
        return Double.isNaN(Double.longBitsToDouble(f))&((f>>51)&1)==1;
    }


    //使用getPriorityQNan之前需要判断是否存在QNan
    public static boolean isContainQNaN(int fa,int fj,int fk){
        return isQNaN(fa)|| isQNaN(fj)|| isQNaN(fk);
    }

    public static boolean isContainQNaN(int fa,int fj){
        return isQNaN(fa)|| isQNaN(fj);
    }

    public static int getPriorityQNaN(int fa,int fj,int fk){
        if(isQNaN(fa))
            return fa;
        if(isQNaN(fj))
            return fj;
        if(isQNaN(fk))
            return fk;
        return 0;
    }

    public static int getPriorityQNaN(int fa,int fj){
        if(isQNaN(fa))
            return fa;
        if(isQNaN(fj))
            return fj;
        return 0;
    }

    public static boolean isContainQNaN(long fa,long fj,long fk){
        return isQNaN(fa)|| isQNaN(fj)|| isQNaN(fk);
    }

    public static boolean isContainQNaN(long fa,long fj){
        return isQNaN(fa)|| isQNaN(fj);
    }

    public static long getPriorityQNaN(long fa,long fj,long fk){
        if(isQNaN(fa))
            return fa;
        if(isQNaN(fj))
            return fj;
        if(isQNaN(fk))
            return fk;
        return 0;
    }

    public static long getPriorityQNaN(long fa,long fj){
        if(isQNaN(fa))
            return fa;
        if(isQNaN(fj))
            return fj;
        return 0;
    }


    //here to get QNan from SNan
    public static int getQNaNFromSNanEqual(int src){
        if(!isSNaN(src))
            return src;
        return src+(1<<22);
    }

    public static long getQNaNFromSNanWide(int src){
        int srcInt=Float.floatToRawIntBits(src);
        //sign
        long result= (long) (srcInt & FLOAT_SIGN_MASK) <<32;
        //exp
        result+=(0x7FF8_0000_0000_0000L);
        //mant
        result+=((long)(srcInt&FLOAT_MANT_MASK))<<(51-22);
        return result;
    }

    public static long getQNaNFromSNanEqual(long src){
        if(!isSNaN(src))
            return src;
        return src+(1L<<51);
    }

    public static float getQNaNFromSNanNarrow(long src){
        //sign
        int result= (int) ((src & DOUBLE_SIGN_MASK) >>32);
        //exp
        result+=(0x7FC0_0000);
        //mant
        result+=((src&DOUBLE_MANT_MASK))>>(51-22);
        return result;
    }


    //获取优先级最高的Nan，先将Snan传播成Qnan，然后再根据Qnan的优先级取
    public static int getPriorityNan(int fa,int fj,int fk){
        fa=getQNaNFromSNanEqual(fa);
        fj=getQNaNFromSNanEqual(fj);
        fk=getQNaNFromSNanEqual(fk);
        if(isQNaN(fa))
            return fa;
        if(isQNaN(fj))
            return fj;
        if(isQNaN(fk))
            return fk;
        return 0;
    }

    public static int getPriorityNan(int fj,int fk){
        fj=getQNaNFromSNanEqual(fj);
        fk=getQNaNFromSNanEqual(fk);
        if(isQNaN(fj))
            return fj;
        if(isQNaN(fk))
            return fk;
        return 0;
    }

    public static long getPriorityNan(long fa,long fj,long fk){
        fa=getQNaNFromSNanEqual(fa);
        fj=getQNaNFromSNanEqual(fj);
        fk=getQNaNFromSNanEqual(fk);
        if(isQNaN(fa))
            return fa;
        if(isQNaN(fj))
            return fj;
        if(isQNaN(fk))
            return fk;
        return 0;
    }

    public static long getPriorityNan(long fj,long fk){
        fj=getQNaNFromSNanEqual(fj);
        fk=getQNaNFromSNanEqual(fk);
        if(isQNaN(fj))
            return fj;
        if(isQNaN(fk))
            return fk;
        return 0;
    }


    //获取例外列表 （此方法不包含非法操作例外和除零例外的获取，只对舍入结果和中间结果判断相关例外有效）

    public static ArrayList<Integer> getExceptionList(Quadruple result,Quadruple intermediateResult,boolean isFloat){
        ArrayList<Integer> exception=new ArrayList<>();
        //非精确
        if(FloatingException.isInexact(intermediateResult,result)){
            exception.add(FloatingException.INEXACT);
        }

        //下溢异常
        if(isFloat){
            if(FloatingException.isUnderflowFloat(intermediateResult)){
                //如果是精确的 cause就不置为1
                //如果是非精确的 cause就置为1
                //如果是陷入的 无论是否精确都要置为1
                if(FloatingException.isInexact(intermediateResult,result)
                        ||(Coprocessor0.getValue(Coprocessor0.FCSR1)&0x0000_0002)!=0){
                    exception.add(FloatingException.UNDERFLOW);
                }
            }
        }
        else{
            if(FloatingException.isUnderflowDouble(intermediateResult)){
                //如果是精确的 cause就不置为1
                //如果是非精确的 cause就置为1
                //如果是陷入的 无论是否精确都要置为1
                if(FloatingException.isInexact(intermediateResult,result)
                        ||(Coprocessor0.getValue(Coprocessor0.FCSR1)&0x0000_0002)!=0){
                    exception.add(FloatingException.UNDERFLOW);
                }
            }
        }

        //上溢异常
        if(FloatingException.isOverflowFloat(intermediateResult)){
            exception.add(FloatingException.OVERFLOW);
        }
        return exception;
    }



    //判断正负无穷直接调用库函数即可



    //round off mode
    //double 有52位尾数
    //manthi有48位尾数 那在mantlo取4位即可
    //舍入必是对规格化数进行的

    //如果数据下溢，则不进行舍入
    //数据下溢


    /**
     * to choose the round off mode by the fsr round off mode
     * <p>
     * the default mode is round ties to even
     * @param intermediateResult the intermediateResult
     * @return the round off number
     */
    public static double getRoundOffResultDouble(Quadruple intermediateResult){
        //0000 0300
       switch ( (Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300) >> 8){
           default ->{
               return roundTiesToEvenDouble(intermediateResult);
           }
           case ROUND_TOWARD_ZERO -> {
                return roundTowardZeroDouble(intermediateResult);
            }
           case ROUND_TOWARDS_POSITIVE -> {
                return roundTowardPositiveDouble(intermediateResult);
            }
           case ROUND_TOWARDS_NEGATIVE -> {
               return roundTowardNegativeDouble(intermediateResult);
            }
       }
    }

    public static float getRoundOffResultFloat(Quadruple intermediateResult){
        //0000 0300
        switch ( (Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300) >> 8){
            default ->{
                return roundTiesToEvenFloat(intermediateResult);
            }
            case ROUND_TOWARD_ZERO -> {
                return roundTowardZeroFloat(intermediateResult);
            }
            case ROUND_TOWARDS_POSITIVE -> {
                return roundTowardPositiveFloat(intermediateResult);
            }
            case ROUND_TOWARDS_NEGATIVE -> {
                return roundTowardNegativeFloat(intermediateResult);
            }
        }
    }

    /**
     * round down
     * @param intermediateResult the intermediate result
     * @return the round off result
     */


    public static double roundDownDouble(Quadruple intermediateResult){
        if(intermediateResult.isNaN())
            return Double.NaN;
        long[] intermediateResultLongs=intermediateResult.toIeee754Longs();
        long result=0;
        //signed
        result=intermediateResultLongs[0]&QUADRUPLE_SIGN_MASK;
        //exp
        long exp=((intermediateResultLongs[0]&QUADRUPLE_EXPONENT_MASK)>>48);
        exp=exp-QUADRUPLE_EXPONENT_BIAS;
        //如果指数太大，超出了范围，就上溢了
        if(exp> Double.MAX_EXPONENT){
            if(result==0){
                return Double.POSITIVE_INFINITY;
            }
            return Double.NEGATIVE_INFINITY;
        }
        //如果指数太小
        if(exp<Double.MIN_EXPONENT){
            //如果非规格化数也无法表示，则直接返回0
            if(intermediateResult.abs().compareTo(new Quadruple(Double.MIN_VALUE))<0){
                return intermediateResult.isNegative()?-0.0:0.0;
            }
            //如果非规格化数可以表示，则进行非规格化构造
            else{
                /*
                    四精度是 1.x
                    双精度是 0.x
                    双精度的指数是 -1022

                    如果是 -1023
                    则尾数位是0.1x
                    如果是 -1024
                    则尾数位是0.01x
                    也就是说右移的位数是 -1022 - (指数)
                 */
                //mant
                long mant=((intermediateResultLongs[0]&QUADRUPLE_MANTHI_MASK)<<3)+(1L<<51)+intermediateResultLongs[1]>>(64-3);
                mant=mant>>(Double.MIN_EXPONENT-exp-1);
                result+=mant;
                return Double.longBitsToDouble(result);

            }
        }
        //如果指数在规格化范围内。
        else{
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

    }

    public static float roundDownFloat(Quadruple intermediateResult){
        if(intermediateResult.isNaN())
            return Float.NaN;
        long[] intermediateResultLongs=intermediateResult.toIeee754Longs();
        int result=0;
        //signed
        result=intermediateResult.isNegative()?FLOAT_SIGN_MASK:0;
        //exp
        int exp=(int)((intermediateResultLongs[0]&QUADRUPLE_EXPONENT_MASK)>>48);
        exp=exp-QUADRUPLE_EXPONENT_BIAS;
        //如果指数太大，超出了范围，就上溢了
        if(exp>Float.MAX_EXPONENT){
            if(result==0){
                return Float.POSITIVE_INFINITY;
            }
            return Float.NEGATIVE_INFINITY;
        }
        //如果指数太小
        if(exp<Float.MIN_EXPONENT){
            //如果非规格化数也无法表示，则直接返回0
            if(intermediateResult.abs().compareTo(new Quadruple(Float.MIN_VALUE))<0){
                return intermediateResult.isNegative()?-0:0;
            }
            //如果非规格化数可以表示，则进行非规格化构造
            else{
                //mant
                int mant=(int) ((intermediateResultLongs[0]&QUADRUPLE_MANTHI_MASK)>>(48-22))+(1<<22);
                mant=mant>>(Float.MIN_EXPONENT-exp-1);
                result+=mant;
                return Float.intBitsToFloat(result);
            }
        }
        else{
            exp=(exp<<23)&FLOAT_EXPONENT_MASK;
            result+=exp;
            //mant
            int mant=(int) ((intermediateResultLongs[0]&QUADRUPLE_MANTHI_MASK)>>(48-23));
            result+=mant;
            return Float.intBitsToFloat(result);
        }
    }

    /**
     * get the round up number , which is the min bits of the floating point , to do the round up
     * @param result the result to round up
     * @return the round up number
     */

    public static long getRoundUpNumDouble(Double result){
        long roundUpNum;
        long resultInt=Double.doubleToRawLongBits(result);
        long exp= ((resultInt&DOUBLE_EXPONENT_MASK) >> 23);
        if(exp-52>0){
            roundUpNum= (resultInt&DOUBLE_SIGN_MASK) +
                    ((exp-52)<<52)+ (0x0000_0000_0000_0001L);
        }
        //如果exp-52=0 则刚好是2^-1022 即无需右移
        else{
            roundUpNum= (resultInt&DOUBLE_SIGN_MASK) +
                    ((0x0008_0000_0000_0001L)>>(52-exp));
        }
        return roundUpNum;
    }

    public static int getRoundUpNumFloat(Float result){
        int roundUpNum;
        int resultInt=Float.floatToRawIntBits(result);
        int exp= ((resultInt&FLOAT_EXPONENT_MASK) >> 23);
        if(exp-23>0){
            roundUpNum= (resultInt&FLOAT_SIGN_MASK) +
                    ((exp-23)<<23)+ (0x0000_0001);
        }
        //如果exp-23=0 则刚好是2^-127 即无需右移
        else{
            roundUpNum= (resultInt&FLOAT_SIGN_MASK) +
                    ((0x0040_0000)>>(23-exp));
        }
        return roundUpNum;
    }

    /**
     * round off to even
     * @param intermediateResult the intermediate result
     * @return the round off result
     */

    public static double roundTiesToEvenDouble(Quadruple intermediateResult){
        return intermediateResult.doubleValue();
    }

    public static float roundTiesToEvenFloat(Quadruple intermediateResult){
        return intermediateResult.floatValue();
    }

    /**
     *  round off toward zero
     * @param intermediateResult the intermediate result
     * @return the round off result
     */

    public static double roundTowardZeroDouble(Quadruple intermediateResult){
        double result=roundDownDouble(intermediateResult);
        if(result==Double.NEGATIVE_INFINITY){
            return -Double.MAX_VALUE;
        }
        else if(result==Double.POSITIVE_INFINITY){
            return Double.MAX_VALUE;
        }

        return result;
    }

    public static float roundTowardZeroFloat(Quadruple intermediateResult){
        float result=roundDownFloat(intermediateResult);
        if(result==Float.NEGATIVE_INFINITY){
            return -Float.MAX_VALUE;
        }
        else if(result== Double.POSITIVE_INFINITY){
            return Float.MAX_VALUE;
        }

        return result;
    }

    /**
     * round off toward positive
     * @param intermediateResult the intermediate result
     * @return the round off result
     */

    public static double roundTowardPositiveDouble(Quadruple intermediateResult){
        double result= roundDownDouble(intermediateResult);
        //Nan
        if (Double.isNaN(result)){
            return result;
        }
        //Inf
        if(result==Double.POSITIVE_INFINITY){
            return Double.POSITIVE_INFINITY;
        }
        if(result==Double.NEGATIVE_INFINITY){
            return -Double.MAX_VALUE;
        }
        //如果截尾后是精确的，那就直接返回
        //如果是负数直接截尾
        if(intermediateResult.isNegative()||intermediateResult.compareTo(new Quadruple(result))==0){
            return result;
        }
        //正数进一
        else{
            //如果是规格化正数
            if(!isUnderflowDouble(intermediateResult)){
                return result+Double.longBitsToDouble(getRoundUpNumDouble(result));
            }
            else{
                return result+Double.MIN_VALUE;
            }
        }
    }

    public static float roundTowardPositiveFloat(Quadruple intermediateResult){
        float result=roundDownFloat(intermediateResult);
        //Nan
        if (Float.isNaN(result)){
            return result;
        }
        //Inf
        if(result==Float.POSITIVE_INFINITY){
            return Float.POSITIVE_INFINITY;
        }
        if(result==Float.NEGATIVE_INFINITY){
            return -Float.MAX_VALUE;
        }
        //如果是负数直接截尾
        if(intermediateResult.isNegative()||intermediateResult.compareTo(new Quadruple(result))==0){
            return result;
        }
        else{
            //如果是规格化正数
            if(!isUnderflowFloat(intermediateResult)){
                return result+Float.intBitsToFloat(getRoundUpNumFloat(result));
            }
            else{
                return result+Float.MIN_VALUE;
            }
        }
    }

    /**
     * round off toward negative
     * @param intermediateResult the intermediate result
     * @return the round off result
     */

    public static double roundTowardNegativeDouble(Quadruple intermediateResult){
        double result= roundDownDouble(intermediateResult);
        //Nan
        if (Double.isNaN(result)){
            return result;
        }
        //Inf
        if(result==Double.NEGATIVE_INFINITY){
            return Double.NEGATIVE_INFINITY;
        }
        if(result==Double.POSITIVE_INFINITY){
            return Double.MAX_VALUE;
        }

        //如果是正数直接截尾
        if(!intermediateResult.isNegative()||intermediateResult.compareTo(new Quadruple(result))==0){
            return result;
        }
        //负数进一
        else{
            //如果是规格化正数
            if(!isUnderflowDouble(intermediateResult)){
                return result-Double.longBitsToDouble(getRoundUpNumDouble(result));
            }
            else{
                return result-Double.MIN_VALUE;
            }
        }
    }

    public static float roundTowardNegativeFloat(Quadruple intermediateResult){
        float result=roundDownFloat(intermediateResult);
        //Nan
        if (Float.isNaN(result)){
            return result;
        }
        //Inf
        if(result==Float.NEGATIVE_INFINITY){
            return Float.NEGATIVE_INFINITY;
        }

        if(result==Float.POSITIVE_INFINITY){
            return Float.MAX_VALUE;
        }

        if(!intermediateResult.isNegative()||intermediateResult.compareTo(new Quadruple(result))==0){
            return result;
        }
        else{
            //如果是规格化正数
            if(!isUnderflowDouble(intermediateResult)){
                return result+Float.intBitsToFloat(getRoundUpNumFloat(result));
            }
            else{
                return result+Float.MIN_VALUE;
            }
        }
    }

}
