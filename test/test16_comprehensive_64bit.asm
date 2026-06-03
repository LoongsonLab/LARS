# 测试16：综合64位运算测试

.data
    test_data: .word 0x12345678

.text
.globl main

main:
    # 综合测试：计算 (a + b) * c - d
    li.w $t0, 10              # a = 10
    li.w $t1, 20              # b = 20
    li.w $t2, 5               # c = 5
    li.w $t3, 30              # d = 30
    
    add.d $t4, $t0, $t1       # t4 = a + b = 30
    mul.d $t5, $t4, $t2       # t5 = (a+b) * c = 150
    sub.d $t6, $t5, $t3       # t6 = ((a+b)*c) - d = 120
    
    # 验证结果
    li.w $a0, 2018
    li.w $a7, 1
    syscall 0
    li.w $a0, 10
    li.w $a7, 11
    syscall 0
    
    # 正常退出
    li.w $a7, 10
    syscall 0

