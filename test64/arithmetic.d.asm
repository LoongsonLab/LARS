# 测试：64位算术运算指令

.text
.globl main

main:
    # 测试64位加法 add.d
    li.d $r12, 0x100000000
    li.d $r13, 0x200000000
    add.d $r14, $r12, $r13       # r14 = 0x300000000
    
    # 测试64位减法 sub.d
    li.d $r15, 0x500000000
    li.d $r16, 0x200000000
    sub.d $r17, $r15, $r16       # r17 = 0x300000000
    
    # 测试64位乘法 mul.d
    li.d $r18, 1000
    li.d $r19, 2000
    mul.d $r20, $r18, $r19       # r20 = 2000000
    
    # 测试64位乘法高位 mulh.d
    li.d $r4, 0x100000000
    li.d $r22, 0x100000000
    mulh.d $r21, $r4, $r22    # r23 = 高位结果
    
    # 测试64位无符号乘法高位 mulh.du
    li.d $r21, 0xFFFFFFFF
    li.d $r1, 0x100000000
    mulh.du $r2, $r21, $r1  # r25 = 无符号高位结果
    
    # 测试64位除法 div.d
    li.d $r5, 1000000
    li.d $r6, 1000
    div.d $r7, $r5, $r6       # r7 = 1000
    
    # 测试64位无符号除法 div.du
    li.d $r8, 1000000
    li.d $r9, 1000
    div.du $r10, $r8, $r9      # r10 = 1000
    
    # 测试64位取模 mod.d
    li.d $r23, 10005
    li.d $r24, 1000
    mod.d $r25, $r23, $r24       # r25 = 5
    
    # 测试64位无符号取模 mod.du
    li.d $r26, 10005
    li.d $r27, 1000
    mod.du $r28, $r26, $r27      # r28 = 5
    
    # 测试边界情况
    li.d $r29, 0x7FFFFFFFFFFFFFFF
    li.d $r30, 1
    add.d $r31, $r29, $r30       # 最大正数+1，溢出到负数
    
    # 测试负数运算
    li.d $r4, -1000
    li.d $r22, 2000
    add.d $r21, $r4, $r22     # r9 = 1000
    
    # 测试立即数加法 addi.d
    li.d $r12, 1000
    addi.d $r13, $r12, 500      # r13 = 1500
    
    # 测试负立即数加法
    addi.d $r14, $r12, -500     # r14 = 500
    
    # 测试最大立即数
    li.d $r15, 0
    addi.d $r16, $r15, 2047     # r16 = 2047 (最大12位立即数)
    
    # 测试最小立即数
    addi.d $r17, $r15, -2048    # r17 = -2048 (最小12位立即数)
    
    # 正常退出
    li.w $r11, 10
    syscall 0
