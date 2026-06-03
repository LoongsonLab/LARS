# 测试：64位立即数无符号小于指令 sltui

.text
.globl main

main:
    # 测试64位立即数无符号小于 sltui (基本比较)
    li.d $r12, 1000
    sltui $r15, $r12, 2000   # r15 = 1 (1000 < 2000)
    
    # 测试无符号范围
    li.d $r7, 0xFFFFFFFFFFFFFF00
    sltui $r9, $r7, 0xFF     # r9 = 0 (大无符号值不小于 255)
    
    # 测试边界值
    li.d $r23, 0x7FFFFFFFFFFFFFFF
    sltui $r25, $r23, 2047   # r25 = 0 (最大正数 > 2047)
    
    # 测试立即数最大值
    li.d $r29, 0
    sltui $r30, $r29, 2047   # r30 = 1 (0 < 2047)
    
    # 测试立即数最小值
    li.d $r31, 0
    sltui $r7, $r31, 0       # r7 = 0 (0 不小于 0)
    
    # 正常退出
    li.w $r11, 10
    syscall 0
