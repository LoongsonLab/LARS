# 测试：64位乘法指令 mul.d

.text
.globl main

main:
    # 测试64位乘法 mul.d
    li.d $r18, 1000
    li.d $r19, 2000
    mul.d $r20, $r18, $r19       # r20 = 2000000
    
    # 测试负数乘法
    li.d $r7, -1000
    li.d $r8, 2000
    mul.d $r9, $r7, $r8     # r9 = -2000000
    
    # 测试大数乘法
    li.d $r29, 0x100000000
    li.d $r30, 0x10
    mul.d $r31, $r29, $r30       # r31 = 0x1000000000
    
    # 正常退出
    li.w $r11, 10
    syscall 0
