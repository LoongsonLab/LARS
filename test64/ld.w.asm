# 测试：加载字指令 ld.w

.data
    test_data: .word 0x78563412, 0xFEDCBA98

.text
.globl main

main:
    la $r11, test_data

    # 测试加载字 ld.w
    ld.w $r12, $r11, 0    # r12 = 0x78563412 (有符号扩展)
    
    # 测试偏移访问
    ld.w $r13, $r11, 4    # r13 = 0xFEDCBA98
    
    # 测试高字
    ld.w $r14, $r11, 4    # r14 = 0xFEDCBA98
    
    # 正常退出
    li.w $r11, 10
    syscall 0
