# Memory Access Visualization Test
# 用于测试 Memory Reference Visualization 工具
# 此程序会产生大量内存读写操作，展示热力图效果

.data
    buffer: .space 64          # 64字节缓冲区 (16个字)
    counter: .word 0           # 计数器
    result: .word 0            # 结果存储

.text
main:
    # 初始化缓冲区 - 写入16个字
    la $t0, buffer             # t0 = buffer地址
    addi.w $t1, $zero, 16      # 循环计数 = 16
    addi.w $t2, $zero, 0       # 索引 = 0
    
init_loop:
    beq $t2, $t1, init_done    # 如果索引 == 16，跳转
    slli.w $t3, $t2, 2         # t3 = 索引 * 4 (字节偏移)
    add.w $t4, $t0, $t3        # t4 = buffer地址 + 偏移
    st.w $t2, $t4, 0           # 存储索引值到buffer[i]
    addi.w $t2, $t2, 1         # 索引++
    b init_loop                 # 继续循环
    
init_done:
    # 读取并累加缓冲区内容
    addi.w $t2, $zero, 0       # 索引 = 0
    addi.w $t5, $zero, 0       # 累加和 = 0
    
read_loop:
    beq $t2, $t1, read_done    # 如果索引 == 16，跳转
    slli.w $t3, $t2, 2         # t3 = 索引 * 4
    add.w $t4, $t0, $t3        # t4 = buffer地址 + 偏移
    ld.w $t6, $t4, 0           # 读取buffer[i]到t6
    add.w $t5, $t5, $t6        # 累加
    addi.w $t2, $t2, 1         # 索引++
    b read_loop                 # 继续循环
    
read_done:
    # 存储累加结果
    la $t0, result
    st.w $t5, $t0, 0           # 存储结果
    
    # 重复访问某些地址以产生热力效果
    la $t0, buffer
    addi.w $t1, $zero, 10      # 重复10次
    
repeat_loop:
    beq $t1, $zero, repeat_done
    addi.w $t1, $t1, -1
    
    # 访问buffer[0], buffer[4], buffer[8]
    ld.w $t2, $t0, 0
    ld.w $t3, $t0, 16
    ld.w $t4, $t0, 32
    
    # 写回这些位置
    addi.w $t2, $t2, 1
    addi.w $t3, $t3, 1
    addi.w $t4, $t4, 1
    st.w $t2, $t0, 0
    st.w $t3, $t0, 16
    st.w $t4, $t0, 32
    
    b repeat_loop
    
repeat_done:
    # 更新counter
    la $t0, counter
    ld.w $t1, $t0, 0
    addi.w $t1, $t1, 1
    st.w $t1, $t0, 0
    
    # 结束
    nop
