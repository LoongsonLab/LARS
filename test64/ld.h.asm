# 测试：加载半字指令 ld.h

.data
    test_data: .half 0x9ABC, 0x7856, 0x3412, 0x0000

.text
.globl main

main:
    la $r11, test_data

    # 测试加载半字 ld.h
    ld.h $r12, $r11, 0    # r12 = 0x9ABC (有符号扩展)
    
    # 测试偏移访问
    ld.h $r13, $r11, 2    # r13 = 0x7856
    
    # 测试高半字
    ld.h $r14, $r11, 6    # r14 = 0x3412
    
    # 正常退出
    li.w $r11, 10
    syscall 0
