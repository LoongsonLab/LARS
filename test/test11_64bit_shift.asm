# 测试11：64位移位运算测试（不触发例外）

.data
    test_data: .word 0x12345678

.text
.globl main

main:
    li.w $t0, 0x100
    li.w $t1, 4
    
    # 测试64位移位
    sll.d $t2, $t0, $t1       # 逻辑左移
    srl.d $t3, $t0, $t1       # 逻辑右移
    sra.d $t4, $t0, $t1       # 算术右移
    
    # 测试立即数移位
    slli.d $t5, $t0, 8        # 立即数逻辑左移
    srli.d $t6, $t0, 8        # 立即数逻辑右移
    srai.d $t7, $t0, 8        # 立即数算术右移
    
    li.w $a0, 2013
    li.w $a7, 1
    syscall 0
    li.w $a0, 10
    li.w $a7, 11
    syscall 0
    
    # 正常退出
    li.w $a7, 10
    syscall 0

