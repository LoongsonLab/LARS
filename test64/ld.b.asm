# 测试：加载字节指令 ld.b

.data
    test_data: .byte 0xEF, 0xDE, 0xBC, 0x9A, 0x78, 0x56, 0x34, 0x12

.text
.globl main

main:
    la $r11, test_data

    # 测试加载字节 ld.b
    ld.b $r12, $r11, 0    # r12 = 0xEF (有符号扩展)
    
    # 测试偏移访问
    ld.b $r13, $r11, 7    # r13 = 0x12
    
    # 测试高字节
    ld.b $r14, $r11, 4    # r14 = 0x78
    
    # 正常退出
    li.w $r11, 10
    syscall 0
