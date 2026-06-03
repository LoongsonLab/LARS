# 测试：64位按位或非指令 nor.d

.text
.globl main

main:
    # 测试64位按位或非 nor.d
    li.d $r18, 0x0000000012345678
    li.d $r19, 0x000000009ABCDEF0
    nor.d $r20, $r18, $r19       # r20 = ~(r18 | r19)
    
    # 测试全0的nor
    li.d $r26, 0x0000000000000000
    li.d $r27, 0x0000000000000000
    nor.d $r28, $r26, $r27       # r28 = 0xFFFFFFFFFFFFFFFF
    
    # 测试高64位操作
    li.d $r12, 0x123456789ABCDEF0
    li.d $r13, 0xFEDCBA9876543210
    nor.d $r17, $r12, $r13        # r17 = ~(r12 | r13) = 0x0101016001010110
    
    # 正常退出
    li.w $r11, 10
    syscall 0
