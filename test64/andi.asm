# 测试：立即数按位与指令 andi（已支持64位）

.text
.globl main

main:
    # 测试立即数按位与 andi（已支持64位）
    li.d $r14, 0xFFFFFFFFFFFFFFFF
    andi $r15, $r14, 0xFFF    # r25 = 0x0000000000000FFF
    
    # 测试立即数最大值
    li.d $r31, 0x0000000000000000
    andi $r23, $r31, 0xFFF      # r7 = 0x0000000000000000
    
    # 测试立即数零
    andi $r24, $r31, 0x0       # r10 = 0x0000000000000000
    
    # 测试高64位操作
    li.d $r12, 0x123456789ABCDEF0
    andi $r13, $r12, 0xFFFF     # r13 = 0x000000000000DEF0
    
    # 正常退出
    li.w $r11, 10
    syscall 0
