# 测试：64位逻辑运算指令

.text
.globl main

main:
    # 测试64位按位与 and.d
    li.d $r12, 0xFFFFFFFFFFFFFFFF
    li.d $r13, 0x00000000FFFFFFFF
    and.d $r14, $r12, $r13       # r14 = 0x00000000FFFFFFFF
    
    # 测试64位按位或 or.d
    li.d $r15, 0x0000000012345678
    li.d $r16, 0x000000009ABCDEF0
    or.d $r17, $r15, $r16        # r17 = 0x000000009ABCFEF8
    
    # 测试64位按位或非 nor.d
    li.d $r18, 0x0000000012345678
    li.d $r19, 0x000000009ABCDEF0
    nor.d $r20, $r18, $r19       # r20 = ~(r18 | r19)
    
    # 测试64位按位异或 xor.d
    li.d $r21, 0xFFFFFFFFFFFFFFFF
    li.d $r22, 0x0000000012345678
    xor.d $r23, $r21, $r22       # r23 = 0xFFFFFFFFEDCBA987
    
    # 测试立即数按位与 andi（已支持64位）
    li.d $r24, 0xFFFFFFFFFFFFFFFF
    andi $r25, $r24, 0xFFF       # r25 = 0x0000000000000FFF
    
    # 测试立即数按位或 ori（已支持64位）
    li.d $r26, 0x0000000012340000
    ori $r27, $r26, 0xEF0        # r27 = 0x0000000012340EF0
    
    # 测试立即数按位异或 xori（已支持64位）
    li.d $r28, 0x0000000012345678
    xori $r29, $r28, 0xFFF       # r29 = 0x0000000012345987
    
    # 测试64位边界情况
    li.d $r23, 0x8000000000000000
    li.d $r24, 0x7FFFFFFFFFFFFFFF
    and.d $r25, $r23, $r24       # r25 = 0x0000000000000000
    
    # 测试全1和全0
    li.d $r26, 0xFFFFFFFFFFFFFFFF
    li.d $r27, 0x0000000000000000
    and.d $r28, $r26, $r27       # r28 = 0x0000000000000000
    or.d $r29, $r26, $r27        # r29 = 0xFFFFFFFFFFFFFFFF
    xor.d $r30, $r26, $r26       # r30 = 0x0000000000000000
    
    # 测试立即数最大值
    li.d $r31, 0x0000000000000000
    andi $r7, $r31, 0xFFF        # r7 = 0x0000000000000000
    ori $r8, $r31, 0xFFF         # r8 = 0x0000000000000FFF
    xori $r9, $r31, 0xFFF        # r9 = 0x0000000000000FFF
    
    # 测试立即数零
    andi $r10, $r31, 0x0         # r10 = 0x0000000000000000
    ori $r11, $r31, 0x0          # r11 = 0x0000000000000000
    xori $r12, $r31, 0x0         # r12 = 0x0000000000000000
    
    # 测试高64位操作
    li.d $r12, 0x123456789ABCDEF0
    li.d $r13, 0xFEDCBA9876543210
    and.d $r14, $r12, $r13       # r14 = 0x1214121812141210
    or.d $r15, $r12, $r13        # r15 = 0xFEFCFEF8FEFCFEF0
    xor.d $r16, $r12, $r13       # r16 = 0xECE8ECE0ECE8ECE0
    nor.d $r17, $r12, $r13       # r17 = 0x010301070103010F
    
    # 正常退出
    li.w $r11, 10
    syscall 0
