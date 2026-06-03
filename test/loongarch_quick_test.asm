# ============================================
# LoongArch 快速测试样例 - loongarch_quick_test.asm
# 演示LoongArch核心指令和基本功能
# ============================================

.data
    # 数据段定义
    msg_start:      .asciiz "LoongArch 快速测试开始\n"
    msg_add:        .asciiz "加法测试: "
    msg_sub:        .asciiz "减法测试: "
    msg_logic:      .asciiz "逻辑运算测试: "
    msg_shift:      .asciiz "移位运算测试: "
    msg_branch:     .asciiz "分支测试: "
    msg_memory:     .asciiz "内存访问测试: "
    msg_end:        .asciiz "\n测试完成\n"
    newline:        .asciiz "\n"
    space:          .asciiz " "
    
    # 测试数据
    test_array:     .word 100, 200, 300, 400, 500
    result:         .word 0
    
.text
    .globl main
    
main:
    # ============================================
    # 1. 开始信息
    # ============================================
    li $a7, 4
    la $a0, msg_start
    syscall
    
    # ============================================
    # 2. 基本算术运算测试
    # ============================================
    li $a7, 4
    la $a0, msg_add
    syscall
    
    li $t0, 25
    li $t1, 17
    add.w $t2, $t0, $t1      # $t2 = 25 + 17 = 42
    
    li $a7, 1
    move $a0, $t2
    syscall
    
    li $a7, 4
    la $a0, newline
    syscall
    
    # 减法测试
    li $a7, 4
    la $a0, msg_sub
    syscall
    
    sub.w $t3, $t0, $t1      # $t3 = 25 - 17 = 8
    
    li $a7, 1
    move $a0, $t3
    syscall
    
    li $a7, 4
    la $a0, newline
    syscall
    
    # ============================================
    # 3. 逻辑运算测试
    # ============================================
    li $a7, 4
    la $a0, msg_logic
    syscall
    
    li $t4, 0x00FF00FF
    li $t5, 0x0F0F0F0F
    
    and $t6, $t4, $t5        # 按位与
    or  $t7, $t4, $t5        # 按位或
    xor $t8, $t4, $t5        # 按位异或
    
    # 输出逻辑运算结果
    li $a7, 34               # 输出十六进制
    move $a0, $t6
    syscall
    
    li $a7, 4
    la $a0, space
    syscall
    
    move $a0, $t7
    li $a7, 34
    syscall
    
    li $a7, 4
    la $a0, space
    syscall
    
    move $a0, $t8
    li $a7, 34
    syscall
    
    li $a7, 4
    la $a0, newline
    syscall
    
    # ============================================
    # 4. 移位运算测试
    # ============================================
    li $a7, 4
    la $a0, msg_shift
    syscall
    
    li $s0, 0x0000000F
    
    sll.w $s1, $s0, 4        # 左移4位: 0x000000F0
    srl.w $s2, $s0, 2        # 逻辑右移2位: 0x00000003
    sra.w $s3, $s0, 1        # 算术右移1位: 0x00000007
    
    # 输出移位结果
    li $a7, 34
    move $a0, $s1
    syscall
    
    li $a7, 4
    la $a0, space
    syscall
    
    move $a0, $s2
    li $a7, 34
    syscall
    
    li $a7, 4
    la $a0, space
    syscall
    
    move $a0, $s3
    li $a7, 34
    syscall
    
    li $a7, 4
    la $a0, newline
    syscall
    
    # ============================================
    # 5. 条件分支测试
    # ============================================
    li $a7, 4
    la $a0, msg_branch
    syscall
    
    li $t0, 10
    li $t1, 20
    
    # beq 测试
    beq $t0, $t1, skip_beq   # 不相等，跳过
    li $a0, 1                # 执行这里
    j after_beq
    
skip_beq:
    li $a0, 0                # 不会执行
    
after_beq:
    li $a7, 1
    syscall
    
    li $a7, 4
    la $a0, space
    syscall
    
    # bne 测试
    bne $t0, $t1, skip_bne   # 不相等，跳转
    li $a0, 0                # 不会执行
    j after_bne
    
skip_bne:
    li $a0, 2                # 执行这里
    
after_bne:
    li $a7, 1
    syscall
    
    li $a7, 4
    la $a0, newline
    syscall
    
    # ============================================
    # 6. 内存访问测试
    # ============================================
    li $a7, 4
    la $a0, msg_memory
    syscall
    
    la $s4, test_array       # 加载数组地址
    
    # 读取数组元素
    lw $s5, 0($s4)           # 第一个元素: 100
    lw $s6, 4($s4)           # 第二个元素: 200
    
    # 计算和
    add.w $s7, $s5, $s6      # 100 + 200 = 300
    
    # 存储结果
    sw $s7, 16($s4)          # 存储到数组末尾
    
    # 验证存储
    lw $s8, 16($s4)          # 重新加载
    
    li $a7, 1
    move $a0, $s8
    syscall
    
    li $a7, 4
    la $a0, newline
    syscall
    
    # ============================================
    # 7. 简单循环测试
    # ============================================
    li $t0, 0                # 计数器
    li $t1, 5                # 循环次数
    li $t2, 0                # 累加器
    
loop:
    addi.w $t2, $t2, 10      # 每次加10
    addi.w $t0, $t0, 1       # 计数器加1
    blt $t0, $t1, loop       # 如果$t0 < $t1，继续循环
    
    # 输出循环结果
    li $a7, 1
    move $a0, $t2            # 应该输出50 (5 × 10)
    syscall
    
    li $a7, 4
    la $a0, newline
    syscall
    
    # ============================================
    # 8. 程序结束
    # ============================================
    li $a7, 4
    la $a0, msg_end
    syscall
    
    li $a7, 10               # 系统调用号: exit
    syscall

# ============================================
# 测试预期输出:
# LoongArch 快速测试开始
# 加法测试: 42
# 减法测试: 8
# 逻辑运算测试: f0f0f 0fff0fff f0f00f0
# 移位运算测试: f0 3 7
# 分支测试: 1 2
# 内存访问测试: 300
# 50
# 测试完成
# ============================================