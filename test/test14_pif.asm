# 测试14：Ecode=0x3, EsubCode=0 - 取指操作页无效例外 (PIF)

.data
    test_data: .word 0x12345678

.text
.globl main

main:
    # 跳转到无效地址
    lu12i.w $t0, 0xFFF
    ori $t0, $t0, 0xFFC
    jirl $zero, $t0, 0        # 跳转到无效地址
    
    li.w $a0, 2016
    li.w $a7, 1
    syscall 0
    li.w $a0, 10
    li.w $a7, 11
    syscall 0
    
    # 正常退出
    li.w $a7, 10
    syscall 0

