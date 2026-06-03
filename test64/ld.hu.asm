# 测试：加载半字无符号指令 ld.hu

.data
    test_data: .half 0x9ABC, 0x7856, 0x3412, 0x0000

.text
.globl main

main:
    la $r11, test_data

    # 测试加载半字无符号 ld.hu
    ld.hu $r12, $r11, 0   # r12 = 0x0000000000009ABC (无符号扩展)
    
    # 测试偏移访问
    ld.hu $r13, $r11, 2    # r13 = 0x0000000000007856
    
    # 测试高半字
    ld.hu $r14, $r11, 6    # r14 = 0x0000000000003412
    
    # 测试边界值
    ld.hu $r15, $r11, 0    # r15 = 0x0000000000009ABC (0x9ABC 无符号扩展)
    
    # 正常退出
    li.w $r11, 10
    syscall 0
