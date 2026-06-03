# 测试1：正常访问（不触发例外）- 32位

.data
    test_data: .word 0x12345678

.text
.globl main

main:
    la $t0, test_data         # 加载数据段标签地址
    ld.w $t1, $t0, 0          # 从有效地址加载数据
    
    li.w $a0, 1001
    li.w $a7, 1
    syscall 0
    li.w $a0, 10
    li.w $a7, 11
    syscall 0
    
    # 正常退出
    li.w $a7, 10
    syscall 0

