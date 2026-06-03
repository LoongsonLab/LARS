# 测试：64位乘法高位指令 mulh.d

.text
.globl main

main:
    # 测试64位乘法高位 mulh.d
    li.d $r21, 0x100000000
    li.d $r22, 0x100000000
    mulh.d $r23, $r21, $r22    # r23 = 高位结果
    
    # 测试负数乘法高位
    li.d $r7, -1
    li.d $r8, 0x100000000
    mulh.d $r9, $r7, $r8    # r9 = -1 (符号扩展)
    
    # 测试边界值
    li.d $r29, 0x7FFFFFFFFFFFFFFF
    li.d $r30, 2
    mulh.d $r31, $r29, $r30       # r31 = 高位结果
    
    # 正常退出
    li.w $r11, 10
    syscall 0
