# 测试：加载字无符号指令 ld.wu

.data
    test_data: .word 0x78563412, 0xFEDCBA98

.text
.globl main

main:
    la $r11, test_data

    # 测试加载字无符号 ld.wu
    ld.wu $r12, $r11, 0   # r12 = 0x0000000078563412 (无符号扩展)
    
    # 测试偏移访问
    ld.wu $r13, $r11, 4    # r13 = 0x00000000FEDCBA98
    
    # 测试高字
    ld.wu $r14, $r11, 4    # r14 = 0x00000000FEDCBA98
    
    # 测试边界值
    ld.wu $r15, $r11, 0    # r15 = 0x0000000078563412
    
    # 正常退出
    li.w $r11, 10
    syscall 0
