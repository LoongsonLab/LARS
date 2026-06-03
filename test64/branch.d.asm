# 测试：64位分支指令

.text
.globl main

main:
    # 测试相等分支 beq
    li.d $r12, 1000
    li.d $r13, 1000
    beq $r12, $r13, equal_branch    # 跳转到equal_branch
    li.d $r14, 0                   # 不执行
    b end_test
    
equal_branch:
    li.d $r14, 1                   # 执行，r14 = 1
    
end_test:
    # 测试不等分支 bne
    li.d $r15, 1000
    li.d $r16, 2000
    bne $r15, $r16, not_equal       # 跳转到not_equal
    li.d $r17, 0                   # 不执行
    b after_bne
    
not_equal:
    li.d $r17, 1                   # 执行，r17 = 1
    
after_bne:
    # 测试小于分支 blt
    li.d $r18, 1000
    li.d $r19, 2000
    blt $r18, $r19, less_than      # 跳转到less_than
    li.d $r20, 0                   # 不执行
    b after_blt
    
less_than:
    li.d $r20, 1                   # 执行，r20 = 1
    
after_blt:
    # 测试大于等于分支 bge
    li.d $r4, 2000
    li.d $r5, 1000
    bge $r4, $r5, greater_equal  # 跳转到greater_equal
    li.d $r6, 0                  # 不执行
    b after_bge
    
greater_equal:
    li.d $r6, 1                  # 执行，r23 = 1
    
after_bge:
    # 测试无符号小于分支 bltu
    li.d $r23, 1000
    li.d $r24, 2000
    bltu $r23, $r24, less_than_u   # 跳转到less_than_u
    li.d $r25, 0                   # 不执行
    b after_bltu
    
less_than_u:
    li.d $r25, 1                   # 执行，r25 = 1
    
after_bltu:
    # 测试无符号大于等于分支 bgeu
    li.d $r26, 2000
    li.d $r27, 1000
    bgeu $r26, $r27, greater_equal_u  # 跳转到greater_equal_u
    li.d $r28, 0                   # 不执行
    b after_bgeu
    
greater_equal_u:
    li.d $r28, 1                   # 执行，r28 = 1
    
after_bgeu:
    # 测试零分支 beqz
    li.d $r29, 0
    beq $r29, $r0, zero_branch    # 跳转到zero_branch
    li.d $r30, 0                   # 不执行
    b after_beqz
    
zero_branch:
    li.d $r30, 1                   # 执行，r30 = 1
    
after_beqz:
    # 测试非零分支 bnez
    li.d $r31, 1000
    bne $r31, $r0, not_zero       # 跳转到not_zero
    li.d $r7, 0                   # 不执行
    b after_bnez
    
not_zero:
    li.d $r7, 1                   # 执行，r7 = 1
    
after_bnez:
    # 测试小于零分支 bltz
    li.d $r8, -1000
    bltz $r8, less_than_zero    # 跳转到less_than_zero
    li.d $r9, 0                  # 不执行
    b after_bltz
    
less_than_zero:
    li.d $r9, 1                  # 执行，r9 = 1
    
after_bltz:
    # 测试大于等于零分支 bgez
    li.d $r12, 1000
    bgez $r12, greater_equal_zero  # 跳转到greater_equal_zero
    li.d $r13, 0                   # 不执行
    b after_bgez
    
greater_equal_zero:
    li.d $r13, 1                   # 执行，r13 = 1
    
after_bgez:
    # 测试等于零分支 beqz (零值)
    li.d $r14, 0
    beq $r14, $r0, is_zero        # 跳转到is_zero
    li.d $r15, 0                   # 不执行
    b after_zero_test
    
is_zero:
    li.d $r15, 1                   # 执行，r15 = 1
    
after_zero_test:
    # 测试负数比较
    li.d $r16, -1000
    li.d $r17, -2000
    blt $r16, $r17, negative_lt    # 跳转(-1000 > -2000，不跳转)
    li.d $r18, 1                   # 执行，r18 = 1
    b after_negative_test
    
negative_lt:
    li.d $r18, 0                   # 不执行
    
after_negative_test:
    # 测试边界值分支
    li.d $r19, 0x7FFFFFFFFFFFFFFF
    li.d $r20, 0x8000000000000000
    blt $r19, $r20, boundary_lt    # 跳转(最大正数 < 最小负数)
    li.d $r4, 0                   # 不执行
    b after_boundary_test
    
boundary_lt:
    li.d $r4, 1                   # 执行，r21 = 1
    
after_boundary_test:
    # 测试无符号边界值
    li.d $r23, 0x7FFFFFFFFFFFFFFF
    li.d $r24, 0x8000000000000000
    bltu $r23, $r24, unsigned_boundary_lt  # 不跳转(无符号: 0x7F... > 0x80...)
    li.d $r25, 1                   # 执行，r25 = 1
    b after_unsigned_test
    
unsigned_boundary_lt:
    li.d $r25, 0                   # 不执行
    
after_unsigned_test:
    # 测试相等不跳转
    li.d $r26, 1000
    li.d $r27, 1000
    bne $r26, $r27, equal_skip    # 不跳转
    li.d $r28, 1                   # 执行，r28 = 1
    b after_equal_test
    
equal_skip:
    li.d $r28, 0                   # 不执行
    
after_equal_test:
    # 测试立即数分支
    li.d $r29, 1000
    bltz $r29, positive_lt_zero   # 不跳转(1000 >= 0)
    li.d $r30, 1                   # 执行，r30 = 1
    b after_immediate_test
    
positive_lt_zero:
    li.d $r30, 0                   # 不执行
    
after_immediate_test:
    # 测试64位地址分支
    li.d $r31, 0x100000000
    li.d $r7, 0x200000000
    bltu $r31, $r7, address_branch  # 跳转
    li.d $r12, 1                   # 执行，r12 = 1
    
address_branch:
    # 测试循环结构
    li.d $r13, 10
loop_start:
    addi.d $r13, $r13, -1          # r13 = r13 - 1
    bne $r13, $r0, loop_start     # 循环直到r13=0
    
    # 测试嵌套分支
    li.d $r14, 1000
    li.d $r15, 2000
    li.d $r16, 3000
    
    blt $r14, $r15, first_check    # 跳转(1000 < 2000)
    li.d $r17, 0                   # 不执行
    b after_nested
    
first_check:
    blt $r15, $r16, second_check   # 跳转(2000 < 3000)
    li.d $r17, 0                   # 不执行
    b after_nested
    
second_check:
    li.d $r17, 1                   # 执行，r17 = 1
    
after_nested:
    # 测试反向跳转
    li.d $r18, 5
reverse_loop:
    addi.d $r18, $r18, -1
    bgez $r18, reverse_loop        # 循环直到t6 < 0
    
    # 测试条件组合
    li.d $r19, 1000
    li.d $r20, 1000
    
    beq $r19, $r20, eq_true        # 跳转(相等)
    bne $r19, $r0, eq_false       # 不执行
    b after_combo
    
eq_true:
    li.d $r4, 1                   # 执行，r21 = 1
    b after_combo
    
eq_false:
    li.d $r4, 0
    
after_combo:
    # 正常退出
    li.w $r11, 10
    syscall 0
