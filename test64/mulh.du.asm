# 测试：64位无符号乘法高位指令 mulh.du

.text
.globl main

main:
    # 测试64位无符号乘法高位 mulh.du
    li.d $r23, 0xFFFFFFFF
    li.d $r24, 0x100000000
    mulh.du $r25, $r23, $r24  # r25 = 无符号高位结果
    
    # 测试大数无符号乘法
    li.d $r7, 0xFFFFFFFFFFFFFFFF
    li.d $r8, 0x100000000
    mulh.du $r9, $r7, $r8      # r9 = 无符号高位结果
    
    # 测试边界值
    li.d $r29, 0xFFFFFFFFFFFFFFFF
    li.d $r30, 2
    mulh.du $r31, $r29, $r30   # r31 = 无符号高位结果
    
    # 正常退出
    li.w $r11, 10
    syscall 0
