# 测试10：64位逻辑运算测试（不触发例外）

.data
    test_data: .word 0x12345678

.text
.globl main

main:
    li.w $t0, 0xFF
    li.w $t1, 0xAA
    
    # 测试64位逻辑运算（无后缀版本自动适应64位）
    and $t2, $t0, $t1         # 按位与
    or $t3, $t0, $t1          # 按位或
    xor $t4, $t0, $t1         # 按位异或
    nor $t5, $t0, $t1         # 按位或非
    
    li.w $a0, 2012
    li.w $a7, 1
    syscall 0
    li.w $a0, 10
    li.w $a7, 11
    syscall 0
    
    # 正常退出
    li.w $a7, 10
    syscall 0

