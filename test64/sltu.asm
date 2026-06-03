# 测试：64位无符号小于指令 sltu

.text
.globl main

main:
    # 测试64位无符号小于 sltu (基本比较)
    li.d $r29, 1000
    li.d $r30, 2000
    sltu $r31, $r29, $r30      # r31 = 1 (1000 < 2000)
    
    # 测试无符号大数
    li.d $r7, 0xFFFFFFFFFFFFFFFF
    li.d $r8, 0x100000000
    sltu $r9, $r8, $r7    # r9 = 1 (无符号比较)
    
    # 测试负数作为无符号数
    li.d $r23, -1
    li.d $r24, 0x7FFFFFFFFFFFFFFF
    sltu $r25, $r24, $r23       # r25 = 1 (最大正数 < -1 作为无符号)
    
    # 测试边界值
    li.d $r26, 0x8000000000000000
    li.d $r27, 0x7FFFFFFFFFFFFFFF
    sltu $r28, $r27, $r26       # r28 = 1 (0x7FFF... < 0x8000... 无符号)
    
    # 正常退出
    li.w $r11, 10
    syscall 0
