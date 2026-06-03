# 测试9：64位算术运算测试（不触发例外）

.data
    test_data: .word 0x12345678

.text
.globl main

main:
    # 测试64位加法
    li.w $t0, 1000
    li.w $t1, 2000
    add.d $t2, $t0, $t1       # 64位加法
    
    # 测试64位减法
    sub.d $t3, $t1, $t0       # 64位减法
    
    # 测试64位乘法
    mul.d $t4, $t0, $t1       # 64位乘法
    
    # 测试64位除法
    div.d $t5, $t1, $t0       # 64位除法
    
    li.w $a0, 2011
    li.w $a7, 1
    syscall 0
    li.w $a0, 10
    li.w $a7, 11
    syscall 0
    
    # 正常退出
    li.w $a7, 10
    syscall 0

