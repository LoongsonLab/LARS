# ============================================
# LoongArch 基本分支测试样例 - basic_branch_test.asm
# 演示条件分支、基本算术运算和系统调用
# ============================================

.data
    # 数据段定义
    msg1:       .asciiz "测试开始...\n"
    msg2:       .asciiz "t0 > t1，跳转到 part2\n"
    msg3:       .asciiz "t0 < t1，跳转到 part3\n"
    msg4:       .asciiz "t0 != t1，跳转到 exit1\n"
    msg5:       .asciiz "程序结束\n"
    newline:    .asciiz "\n"
    
.text
    .globl main
    
main:
    # ============================================
    # 1. 初始化寄存器
    # ============================================
    li $t0, 1          # $t0 = 1
    li $t1, 4          # $t1 = 4
    
    # 输出开始信息
    li $a7, 4
    la $a0, msg1
    syscall
    
    # ============================================
    # 2. 条件分支测试 - 类似您提供的代码结构
    # ============================================
    
part1:
    # 输出当前状态
    li $a7, 1
    move $a0, $t0
    syscall
    
    li $a7, 4
    la $a0, newline
    syscall
    
    addi.w $t0, $t0, 1      # $t0 = $t0 + 1
    
    # 如果 t0 >= t1 跳转到 part2
    bge $t0, $t1, part2
    
    # 继续执行 part1 的代码
    j part1                 # 无条件跳转回 part1
    
part2:
    # 输出跳转信息
    li $a7, 4
    la $a0, msg2
    syscall
    
    addi.w $t1, $t1, 2      # $t1 = $t1 + 2
    
    # 如果 t0 < t1 跳转到 part3
    blt $t0, $t1, part3
    
    # 否则继续执行
    j exit1
    
part3:
    # 输出跳转信息
    li $a7, 4
    la $a0, msg3
    syscall
    
    addi.w $t0, $t0, 3      # $t0 = $t0 + 3
    
    # 如果 t0 != t1 跳转到 exit1
    bne $t0, $t1, exit1
    
    # 否则继续执行
    j part1
    
exit1:
    # 输出结束信息
    li $a7, 4
    la $a0, msg4
    syscall
    
    # ============================================
    # 3. 输出最终结果
    # ============================================
    # 输出 t0 的值
    li $a7, 4
    la $a0, newline
    syscall
    
    li $a7, 1
    move $a0, $t0
    syscall
    
    li $a7, 4
    la $a0, newline
    syscall
    
    # 输出 t1 的值
    li $a7, 1
    move $a0, $t1
    syscall
    
    li $a7, 4
    la $a0, newline
    syscall
    
    # ============================================
    # 4. 程序结束
    # ============================================
    li $a7, 4
    la $a0, msg5
    syscall
    
    li $a7, 10        # 系统调用号: exit
    syscall

# ============================================
# 测试执行流程:
# 1. 初始化: $t0=1, $t1=4
# 2. part1循环: $t0从1增加到4
#    - 输出: 1, 2, 3
# 3. 当$t0=4时: bge $t0,$t1,part2 条件成立
#    - 跳转到part2
#    - 输出: "t0 > t1，跳转到 part2"
#    - $t1 = 4 + 2 = 6
# 4. blt $t0,$t1,part3: 4 < 6 成立
#    - 跳转到part3
#    - 输出: "t0 < t1，跳转到 part3"
#    - $t0 = 4 + 3 = 7
# 5. bne $t0,$t1,exit1: 7 != 6 成立
#    - 跳转到exit1
#    - 输出: "t0 != t1，跳转到 exit1"
# 6. 输出最终结果: $t0=7, $t1=6
# ============================================