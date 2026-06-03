# 测试：64位按位异或指令 xor.d

.text
.globl main

main:
    # 测试64位按位异或 xor.d
    li.d $r21, 0xFFFFFFFFFFFFFFFF
    li.d $r22, 0x0000000012345678
    xor.d $r23, $r21, $r22     # r23 = 0xFFFFFFFEDCBA9876
    
    # 测试全1和全0
    li.d $r26, 0xFFFFFFFFFFFFFFFF
    li.d $r27, 0x0000000000000000
    xor.d $r30, $r26, $r26       # r30 = 0x0000000000000000
    
    # 测试高64位操作
    li.d $r12, 0x123456789ABCDEF0
    li.d $r13, 0xFEDCBA9876543210
    xor.d $r16, $r12, $r13        # r16 = 0xECAEE2B0EDE8ACE0
    
    # 正常退出
    li.w $r11, 10
    syscall 0
