# 测试：64位立即数加法指令 addi.d

.text
.globl main

main:
    # 测试立即数加法 addi.d
    li.d $r12, 1000
    addi.d $r13, $r12, 500      # r13 = 1500
    
    # 测试负立即数加法
    addi.d $r14, $r12, -500     # r14 = 500
    
    # 测试最大立即数
    li.d $r15, 0
    addi.d $r16, $r15, 2047     # r16 = 2047 (最大12位立即数)
    
    # 测试最小立即数
    addi.d $r17, $r15, -2048    # r17 = -2048 (最小12位立即数)
    
    # 测试边界情况
    li.d $r29, 0x7FFFFFFFFFFFFFFF
    addi.d $r30, $r29, 1        # r30 = 0x8000000000000000 (溢出)
    
    # 正常退出
    li.w $r11, 10
    syscall 0
