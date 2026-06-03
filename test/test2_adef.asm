# 测试2：Ecode=0x8, EsubCode=0 - 取指地址错误 (ADEF)

.data
    test_data: .word 0x12345678

.text
.globl main

main:
    # 跳转到未对齐的指令地址
    li.w $t0, 1               # 奇数地址
    jirl $zero, $t0, 0        # 跳转到未对齐地址，触发取指地址错误
    
    li.w $a0, 2002
    li.w $a7, 1
    syscall 0
    li.w $a0, 10
    li.w $a7, 11
    syscall 0
    
    # 正常退出
    li.w $a7, 10
    syscall 0

