# 测试：64位按位或指令 or.d

.text
.globl main

main:
    # 测试64位按位或 or.d
    li.d $r15, 0x0000000012345678
    li.d $r16, 0x000000009ABCDEF0
    or.d $r17, $r15, $r16        # r17 = 0x00000000BACDFEF8
    
    # 测试全1和全0
    li.d $r26, 0xFFFFFFFFFFFFFFFF
    li.d $r27, 0x0000000000000000
    or.d $r29, $r26, $r27        # r29 = 0xFFFFFFFFFFFFFFFF
    
    # 测试高64位操作
    li.d $r12, 0x123456789ABCDEF0
    li.d $r13, 0xFEDCBA9876543210
    or.d $r15, $r12, $r13        # r15 = 0xFEFEFE9FFEFEFEF0
    
    # 正常退出
    li.w $r11, 10
    syscall 0
