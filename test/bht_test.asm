# ============================================
# BHT Simulator 测试样例 - bht_test.asm
# 用于测试分支历史表预测功能
# 小于30行，包含多种分支模式
# ============================================

.text
    .globl main
    
main:
    # 初始化寄存器
    li $t0, 0          # 计数器
    li $t1, 5          # 循环次数
    li $t2, 0          # 累加器
    
    # 测试1: 简单循环 - 模式: 多次跳转，最后不跳转
loop1:
    addi.w $t2, $t2, 1      # 累加
    addi.w $t0, $t0, 1      # 计数器加1
    blt $t0, $t1, loop1     # 条件分支：前4次跳转，第5次不跳转
    
    # 测试2: 嵌套分支 - 模式: 内层循环多次跳转
    li $t0, 0
    li $t3, 3
    
outer_loop:
    li $t4, 0
    li $t5, 2
    
inner_loop:
    addi.w $t4, $t4, 1
    blt $t4, $t5, inner_loop  # 内层循环：2次跳转
    
    addi.w $t0, $t0, 1
    blt $t0, $t3, outer_loop  # 外层循环：3次跳转
    
    # 测试3: 条件分支链 - 模式: 交替跳转
    li $t6, 0
    li $t7, 4
    
branch_chain:
    andi $t8, $t6, 1         # 检查奇偶性
    beq $t8, $zero, even     # 偶数跳转
    
    # 奇数情况
    addi.w $t6, $t6, 1
    blt $t6, $t7, branch_chain
    j end_test
    
even:
    addi.w $t6, $t6, 1
    blt $t6, $t7, branch_chain
    
end_test:
    # 程序结束
    li $a7, 10        # 系统调用号: exit
    syscall

# ============================================
# 分支模式分析:
# 1. loop1: 模式 T,T,T,T,NT (跳转4次，最后不跳转)
# 2. inner_loop: 模式 T,T,NT (每次内层循环跳转2次)
# 3. outer_loop: 模式 T,T,T,NT (外层循环跳转3次)
# 4. branch_chain: 模式 T,NT,T,NT (交替跳转)
# 
# BHT应该能够学习这些模式并提高预测准确率
# ============================================