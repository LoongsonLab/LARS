# 测试15：64位立即数加载测试

.data
    test_data: .word 0x12345678

.text
.globl main

main:
    # 测试64位立即数加载
    addi.d $t0, $zero, 1000   # 64位立即数加法
    addi.d $t1, $t0, 2000     # 64位立即数加法
    
    li.w $a0, 2017
    li.w $a7, 1
    syscall 0
    li.w $a0, 10
    li.w $a7, 11
    syscall 0
    
    # 正常退出
    li.w $a7, 10
    syscall 0

