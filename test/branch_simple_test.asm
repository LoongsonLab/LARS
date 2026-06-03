# ============================================
# LoongArch 简单分支测试
# branch_simple_test.asm
#
# 简化版的分支跳转测试，演示基本控制流
# ============================================

.text
    .globl main

main:
    # 初始化寄存器
    li $t0, 1          # $t0 = 1
    li $t1, 1          # $t1 = 1
    
    # 第一个分支: beq
    # t0 = 1, t1 = 1, 相等跳转到 part1
    beq $t0, $t1, part1
    
    # 不相等时的路径（本例不会执行）
    j exit1

part3:
    # t0 = t0 + 3
    addi.w $t0, $t0, 3
    
    # t0 != t1 时跳转到 exit1
    bne $t0, $t1, exit1
    
    # 否则继续
    j exit1

part1:
    # t0 = t0 + 1 = 2
    addi.w $t0, $t0, 1
    
    # 如果 t0 >= t1 跳转到 part2
    bge $t0, $t1, part2
    
    # 否则继续
    j exit1

part2:
    # t1 = t1 + 2 = 3
    addi.w $t1, $t1, 2
    
    # 如果 t0 < t1 跳转到 part3
    blt $t0, $t1, part3
    
    # 否则继续
    j exit1

exit1:
    # 输出 t0 的值
    li $a7, 1
    move $a0, $t0
    syscall
    
    # 输出换行
    li $a7, 11
    li $a0, 10         # ASCII 换行符
    syscall
    
    # 输出 t1 的值
    li $a7, 1
    move $a0, $t1
    syscall
    
    # 输出换行
    li $a7, 11
    li $a0, 10
    syscall
    
    # 程序结束
    li $a7, 10
    syscall

# ============================================
# 执行流程:
# 1. t0=1, t1=1
# 2. beq → part1: t0=2
# 3. bge → part2: t1=3
# 4. blt → part3: t0=5
# 5. bne → exit1
# 最终: t0=5, t1=3
# ============================================
