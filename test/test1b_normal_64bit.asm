# 测试1b：正常访问（不触发例外）- 64位

.data
    test_data64: .word 0x12345678, 0x9ABCDEF0

.text
.globl main

main:
    la $t0, test_data64       # 加载64位数据标签地址
    ld.d $t1, $t0, 0          # 使用64位加载指令
    
    # 测试64位加法
    li.w $t2, 100
    li.w $t3, 200
    add.d $t4, $t2, $t3       # 使用新添加的add.d指令
    
    li.w $a0, 1002
    li.w $a7, 1
    syscall 0
    li.w $a0, 10
    li.w $a7, 11
    syscall 0
    
    # 正常退出
    li.w $a7, 10
    syscall 0

