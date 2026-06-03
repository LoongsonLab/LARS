# 测试：64位有符号小于指令 slt

.text
.globl main

main:
    # 测试64位有符号小于 slt (基本比较)
    li.d $r12, 1000
    li.d $r13, 2000
    slt $r14, $r12, $r13       # r14 = 1 (1000 < 2000)
    
    # 测试反向比较
    slt $r15, $r13, $r12       # r15 = 0 (2000 < 1000 为假)
    
    # 测试相等
    slt $r16, $r12, $r12       # r16 = 0 (相等不小于)
    
    # 测试负数比较
    li.d $r23, -2000
    li.d $r24, 1000
    slt $r25, $r23, $r24       # r25 = 1 (-2000 < 1000)
    
    # 测试大数比较
    li.d $r26, 0x7FFFFFFFFFFFFFFF
    li.d $r27, 0x7FFFFFFFFFFFFFFE
    slt $r28, $r26, $r27       # r28 = 0 (最大正数不小于次大正数)
    
    # 测试零比较
    li.d $r29, -1
    li.d $r30, 0
    slt $r31, $r29, $r30       # r31 = 1 (-1 < 0)
    
    # 正常退出
    li.w $r11, 10
    syscall 0
