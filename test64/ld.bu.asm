# 测试：加载字节无符号指令 ld.bu

.data
    test_data: .byte 0xEF, 0xDE, 0xBC, 0x9A, 0x78, 0x56, 0x34, 0x12

.text
.globl main

main:
    la $r11, test_data

    # 测试加载字节无符号 ld.bu
    ld.bu $r12, $r11, 0   # r12 = 0x00000000000000EF (无符号扩展)
    
    # 测试偏移访问
    ld.bu $r13, $r11, 7    # r13 = 0x0000000000000012
    
    # 测试高字节
    ld.bu $r14, $r11, 4    # r14 = 0x0000000000000078
    
    # 测试边界值
    ld.bu $r15, $r11, 0    # r15 = 0x00000000000000EF (0xEF 无符号扩展)
    
    # 正常退出
    li.w $r11, 10
    syscall 0
