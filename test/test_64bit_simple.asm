# 64位指令简单测试
.text
.globl main
main:
    add.d $t0, $zero, $zero   # t0 = 0
    addi.d $t0, $t0, 0x12   # 64位立即数加法
    slli.d $t1, $t0, 16       # 64位逻辑左移
    li.w $a7, 10              # exit syscall
    syscall 0
