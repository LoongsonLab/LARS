# 测试：64位按位与指令 and.d

.text
.globl main

main:
    # 测试64位按位与 and.d
    li.d $r12, 0xFFFFFFFFFFFFFFFF
    li.d $r13, 0x00000000FFFFFFFF
    and.d $r14, $r12, $r13       # r14 = 0x00000000FFFFFFFF
    
    # 测试边界情况
    li.d $r23, 0x8000000000000000
    li.d $r24, 0x7FFFFFFFFFFFFFFF
    and.d $r25, $r23, $r24       # r25 = 0x0000000000000000
    
    # 测试全1和全0
    li.d $r26, 0xFFFFFFFFFFFFFFFF
    li.d $r27, 0x0000000000000000
    and.d $r28, $r26, $r27       # r28 = 0x0000000000000000
    
    # 测试高64位操作
    li.d $r12, 0x123456789ABCDEF0
    li.d $r13, 0xFEDCBA9876543210
    and.d $r14, $r12, $r13       # r14 = 0x1234508812440210
    
    # 正常退出
    li.w $r11, 10
    syscall 0
