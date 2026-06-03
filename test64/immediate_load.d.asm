# 测试：64位立即数加载指令

.text
.globl main

main:
    # 测试64位立即数加载 li.d
    li.d $r12, 0                  # r12 = 0x0000000000000000
    li.d $r13, 1                  # r13 = 0x0000000000000001
    li.d $r14, -1                 # r14 = 0xFFFFFFFFFFFFFFFF
    li.d $r15, 0x7FFFFFFFFFFFFFFF # r15 = 最大正数
    li.d $r16, 0x8000000000000000 # r16 = 最小负数
    
    # 测试64位立即数算术运算 addi.d
    li.d $r17, 1000
    addi.d $r18, $r17, 500        # r18 = 1500
    
    addi.d $r19, $r17, -500       # r19 = 500
    
    # 测试边界立即数
    li.d $r20, 0
    addi.d $r21, $r20, 2047       # r21 = 2047 (最大12位立即数)
    addi.d $r22, $r20, -2048     # r22 = -2048 (最小12位立即数)
    
    # 测试lu12i.d (加载高12位立即数到12-31位)
    lu12i.d $r23, 0x123         # r23 = 0x0000000012300000
    lu12i.d $r7, 0xABC         # r24 = 0x00000000ABC00000
    lu12i.d $r8, 0xFFF         # r25 = 0xFFFFFFFFFFF00000 (符号扩展)
    
    # 测试pcaddu12i (PC相对高12位立即数加载)
    pcaddu12i $r9, 0           # r26 = PC + 0
    pcaddu12i $r10, 1           # r27 = PC + 0x1000
    
    # 测试立即数移位组合
    li.d $r12, 0x123
    slli.d $r13, $r12, 12         # r13 = 0x0000000012300000
    
    # 测试立即数与内存访问组合
    li.d $r14, 0x123456789ABCDEF0
    addi.d $r15, $r14, 8          # r15 = test_data + 8
    
    # 测试立即数与算术运算组合
    li.d $r17, 1000
    li.d $r18, 2000
    addi.d $r19, $r17, 500        # r19 = 1500
    add.d $r20, $r19, $r18         # r20 = 3500
    
    # 测试负立即数
    li.d $r21, 1000
    addi.d $r22, $r21, -2000     # r22 = -1000
    
    # 测试立即数边界情况
    li.d $r23, 0x7FFFFFFFFFFFFFFF
    addi.d $r7, $r23, 1        # r24 = 0x8000000000000000 (溢出)
    
    li.d $r8, 0x8000000000000000
    addi.d $r9, $r8, -1       # r26 = 0x7FFFFFFFFFFFFFFF (溢出)
    
    # 测试立即数零操作
    li.d $r10, 1000
    addi.d $r12, $r10, 0         # r12 = 1000 (无变化)
    
    # 测试大立即数通过lu12i.d构造
    lu12i.d $r13, 0x123          # r13 = 0x0000000012300000
    ori $r14, $r13, 0x456         # r14 = 0x0000000012300456
    
    # 测试立即数比较
    li.d $r15, 1000
    slti $r16, $r15, 2000       # r16 = 1 (1000 < 2000)
    slti $r17, $r15, 500        # r17 = 0 (1000 > 500)
    
    # 测试立即数与逻辑运算
    li.d $r18, 0xFFFFFFFFFFFFFFFF
    andi $r19, $r18, 0xFFF        # r19 = 0x0000000000000FFF
    ori $r20, $r18, 0x000         # r20 = 0xFFFFFFFFFFFFFFFF
    xori $r21, $r18, 0xFFF        # r21 = 0xFFFFFFFFFFFFF000
    
    # 测试立即数移位
    li.d $r22, 0x0000000000000001
    slli.d $r23, $r22, 32       # r23 = 0x0000000010000000
    srli.d $r7, $r23, 16       # r24 = 0x0000000000001000
    
    # 测试立即数与分支
    li.d $r8, 10
loop:
    addi.d $r8, $r8, -1
    bnez $r8, loop              # 循环
    
    # 测试立即数加载到不同寄存器
    li.d $r4, 100
    li.d $r5, 200
    li.d $r6, 300
    li.d $r7, 400
    li.d $r8, 500
    li.d $r9, 600
    li.d $r10, 700
    li.d $r11, 800
    
    # 测试立即数运算链
    li.d $r23, 1
    addi.d $r24, $r23, 1          # r24 = 2
    addi.d $r25, $r24, 2          # r25 = 4
    addi.d $r26, $r25, 4          # r26 = 8
    addi.d $r27, $r26, 8          # r27 = 16
    
    # 测试立即数边界组合
    li.d $r28, 0
    addi.d $r29, $r28, 2047       # r29 = 2047
    addi.d $r30, $r29, 2047       # r30 = 4094
    addi.d $r31, $r30, 2047       # r31 = 6141
    
    # 测试立即数负值组合
    li.d $r7, 0
    addi.d $r12, $r7, -2048      # r12 = -2048
    addi.d $r13, $r12, -2048      # r13 = -4096
    addi.d $r14, $r13, -2048      # r14 = -6144
    
    # 测试立即数与高地址
    li.d $r15, 0x100000000       # 高地址
    addi.d $r16, $r15, 0x1000     # r16 = 0x100001000
    addi.d $r17, $r15, -0x1000    # r17 = 0x0FFFF000
    
    # 测试lu12i.d边界
    lu12i.d $r18, 0x000          # r18 = 0x0000000000000000
    lu12i.d $r19, 0x7FF          # r19 = 0x000000007FF00000
    lu12i.d $r20, 0x800          # r20 = 0xFFFFFFFF80000000 (符号扩展)
    lu12i.d $r21, 0xFFF          # r21 = 0xFFFFFFFFFFF00000 (符号扩展)
    
    # 测试pcaddu12i
    pcaddu12i $r22, 0           # r22 = PC
    pcaddu12i $r23, 1           # r23 = PC + 0x1000
    pcaddu12i $r7, 2           # r24 = PC + 0x2000
    
    # 测试立即数加载验证
    li.d $r12, 0x123456789ABCDEF0
    addi.d $r13, $r12, 0          # r13 = 0x123456789ABCDEF0
    andi $r14, $r12, 0xFFFF       # r14 = 0x000000000000DEF0
    
    # 测试立即数与存储
    li.d $r15, 0x1111222233334444
    li.d $r16, 0x100000000        # 使用绝对地址
    st.d $r15, $r16, 0            # 存储立即数值
    
    # 正常退出
    li.w $r11, 10
    syscall 0
