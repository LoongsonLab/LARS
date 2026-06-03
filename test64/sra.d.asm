# 测试：64位算术右移指令 sra.d

.text
.globl main

main:
    # 测试64位算术右移 sra.d
    li.d $r18, 1024
    li.d $r19, 10
    sra.d $r20, $r18, $r19       # r20 = 1
    
    # 测试负数算术右移
    li.d $r23, -1024
    li.d $r24, 10
    sra.d $r25, $r23, $r24       # r25 = -1 (符号保持)
    
    # 测试最大负数右移
    li.d $r29, 0x8000000000000000
    li.d $r30, 1
    sra.d $r31, $r29, $r30       # r31 = 0xC000000000000000 (符号保持)
    
    # 正常退出
    li.w $r11, 10
    syscall 0
