# ============================================
# LoongArch 分支跳转流程测试样例
# branch_parts_flow_test.asm
# 
# 演示条件分支（beq, bne, bge, blt）和程序控制流
# ============================================

.data
    msg_start:      .asciiz "=== 分支跳转流程测试开始 ===\n"
    msg_part1:      .asciiz "进入 part1\n"
    msg_part2:      .asciiz "进入 part2\n"
    msg_part3:      .asciiz "进入 part3\n"
    msg_exit:       .asciiz "进入 exit1\n"
    msg_t0:         .asciiz "t0 = "
    msg_t1:         .asciiz "t1 = "
    msg_newline:    .asciiz "\n"
    msg_end:        .asciiz "=== 测试结束 ===\n"

.text
    .globl main

main:
    # ============================================
    # 初始化
    # ============================================
    # 输出开始信息
    li $a7, 4
    la $a0, msg_start
    syscall
    
    # 初始化寄存器
    li $t0, 1          # $t0 = 1
    li $t1, 1          # $t1 = 1
    
    # 输出初始值
    li $a7, 4
    la $a0, msg_t0
    syscall
    li $a7, 1
    move $a0, $t0
    syscall
    li $a7, 4
    la $a0, msg_newline
    syscall
    
    li $a7, 4
    la $a0, msg_t1
    syscall
    li $a7, 1
    move $a0, $t1
    syscall
    li $a7, 4
    la $a0, msg_newline
    syscall
    
    # ============================================
    # 第一个分支测试: beq (相等跳转)
    # t0 = 1, t1 = 1, 应该跳转到 part1
    # ============================================
    beq $t0, $t1, part1
    
    # 如果不相等会执行到这里（本测试不会执行到）
    j exit1

part1:
    # 输出 part1 信息
    li $a7, 4
    la $a0, msg_part1
    syscall
    
    # t0 = t0 + 1 = 2
    addi.w $t0, $t0, 1
    
    # 输出当前 t0
    li $a7, 4
    la $a0, msg_t0
    syscall
    li $a7, 1
    move $a0, $t0
    syscall
    li $a7, 4
    la $a0, msg_newline
    syscall
    
    # ============================================
    # 第二个分支测试: bge (大于等于跳转)
    # t0 = 2, t1 = 1, 2 >= 1 成立，跳转到 part2
    # ============================================
    bge $t0, $t1, part2
    
    # 如果不满足条件继续执行
    j part3

part2:
    # 输出 part2 信息
    li $a7, 4
    la $a0, msg_part2
    syscall
    
    # t1 = t1 + 2 = 3
    addi.w $t1, $t1, 2
    
    # 输出当前 t1
    li $a7, 4
    la $a0, msg_t1
    syscall
    li $a7, 1
    move $a0, $t1
    syscall
    li $a7, 4
    la $a0, msg_newline
    syscall
    
    # ============================================
    # 第三个分支测试: blt (小于跳转)
    # t0 = 2, t1 = 3, 2 < 3 成立，跳转到 part3
    # ============================================
    blt $t0, $t1, part3
    
    # 如果不满足条件
    j exit1

part3:
    # 输出 part3 信息
    li $a7, 4
    la $a0, msg_part3
    syscall
    
    # t0 = t0 + 3 = 5
    addi.w $t0, $t0, 3
    
    # 输出当前 t0
    li $a7, 4
    la $a0, msg_t0
    syscall
    li $a7, 1
    move $a0, $t0
    syscall
    li $a7, 4
    la $a0, msg_newline
    syscall
    
    # ============================================
    # 第四个分支测试: bne (不相等跳转)
    # t0 = 5, t1 = 3, 5 != 3 成立，跳转到 exit1
    # ============================================
    bne $t0, $t1, exit1
    
    # 如果相等（本测试不会执行到）
    j exit1

exit1:
    # 输出 exit1 信息
    li $a7, 4
    la $a0, msg_exit
    syscall
    
    # ============================================
    # 输出最终结果
    # ============================================
    li $a7, 4
    la $a0, msg_newline
    syscall
    
    li $a7, 4
    la $a0, msg_t0
    syscall
    li $a7, 1
    move $a0, $t0
    syscall
    li $a7, 4
    la $a0, msg_newline
    syscall
    
    li $a7, 4
    la $a0, msg_t1
    syscall
    li $a7, 1
    move $a0, $t1
    syscall
    li $a7, 4
    la $a0, msg_newline
    syscall
    
    # 输出结束信息
    li $a7, 4
    la $a0, msg_end
    syscall
    
    # 程序结束
    li $a7, 10
    syscall

# ============================================
# 预期执行流程:
# ============================================
# 1. 初始化: t0=1, t1=1
# 2. beq t0,t1,part1 → 相等，跳转到 part1
#    - part1: t0 = 2
# 3. bge t0,t1,part2 → 2>=1，跳转到 part2
#    - part2: t1 = 3
# 4. blt t0,t1,part3 → 2<3，跳转到 part3
#    - part3: t0 = 5
# 5. bne t0,t1,exit1 → 5!=3，跳转到 exit1
# 
# 最终结果: t0=5, t1=3
# ============================================
