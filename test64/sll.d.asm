# 测试：64位逻辑左移指令 sll.d

.text
.globl main

main:
    # 测试64位逻辑左移 sll.d
    li.d $r12, 1
    li.d $r13, 10
    sll.d $r14, $r12, $r13       # r14 = 1024
    
    # 测试大数左移
    li.d $r23, 0x100000000
    li.d $r24, 4
    sll.d $r25, $r23, $r24       # r25 = 0x1000000000
    
    # 测试边界情况
    li.d $r29, 0x8000000000000000
    li.d $r30, 1
    sll.d $r31, $r29, $r30       # r31 = 0x0000000000000000 (溢出)
    
    # 正常退出
    li.w $r11, 10
    syscall 0
