# ============================================
# LoongArch 分支跳转测试 - branch_parts_test.asm
# 演示多段分支跳转与条件判断
# ============================================

.data
    msg_start:      .asciiz "=== 分支测试开始 ===\n"
    msg_part1:      .asciiz "进入 part1\n"
    msg_part2:      .asciiz "进入 part2\n"
    msg_part3:      .asciiz "进入 part3\n"
    msg_exit:       .asciiz "=== 分支测试结束 ===\n"
    msg_t0:         .asciiz "t0 = "
    msg_t1:         .asciiz ", t1 = "
    newline:        .asciiz "\n"
    
.text
    .globl main
    
main:
    # ============================================
    # 初始化寄存器
    # ============================================
    li $t0, 1          # $t0 = 1
    li $t1, 4          # $t1 = 4
    
    # 输出开始信息
    li $a7, 4
    la $a0, msg_start
    syscall
    
    # ============================================
    # 核心测试逻辑（用户提供的代码结构）
    # 注意：需要先跳转到入口点，因为汇编器会按顺序处理标签
    # ============================================
    j part1           # 跳转到 part1 开始执行
    
part3:
    # 输出当前 part 信息
    li $a7, 4
    la $a0, msg_part3
    syscall
    
    addi.w $t0, $t0, 3    # t0 = t0 + 3 = 5
    bne $t0, $t1, exit1   # t0和t1不相等就跳转到exit1
    
part1:
    # 输出当前 part 信息
    li $a7, 4
    la $a0, msg_part1
    syscall
    
    addi.w $t0, $t0, 1    # t0 = t0 + 1 = 2
    bge $t0, $t1, part2   # 如果t0大于等于t1就跳转到part2
    
part2:
    # 输出当前 part 信息
    li $a7, 4
    la $a0, msg_part2
    syscall
    
    addi.w $t1, $t1, 2    # t1 = t1 + 2 = 3
    blt $t0, $t1, part3   # 如果t0小于t1就跳转到part3
    
exit1:
    # ============================================
    # 输出最终结果
    # ============================================
    li $a7, 4
    la $a0, msg_t0
    syscall
    
    li $a7, 1
    move $a0, $t0
    syscall
    
    li $a7, 4
    la $a0, msg_t1
    syscall
    
    li $a7, 1
    move $a0, $t1
    syscall
    
    li $a7, 4
    la $a0, newline
    syscall
    
    # 输出结束信息
    li $a7, 4
    la $a0, msg_exit
    syscall
    
    # 程序结束
    li $a7, 10
    syscall

# ============================================
# 代码执行流程分析（初始值: t0=1, t1=4）:
#
# 1. main: 
#    - 初始化: t0=1, t1=4
#    - j part1 (跳转到 part1)
#
# 2. part1:
#    - t0 = t0 + 1 = 2
#    - bge $t0,$t1,part2: 2 >= 4? 不成立，顺序执行到 part2
#
# 3. part2:
#    - t1 = t1 + 2 = 6
#    - blt $t0,$t1,part3: 2 < 6? 成立，跳转到 part3
#
# 4. part3:
#    - t0 = t0 + 3 = 5
#    - bne $t0,$t1,exit1: 5 != 6? 成立，跳转到 exit1
#
# 5. exit1:
#    - 输出结果: t0=5, t1=6
#    - 程序结束
# ============================================
