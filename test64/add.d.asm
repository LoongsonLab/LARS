# 测试：64位加法指令 add.d

.text
.globl main

main:
    # 测试64位加法 add.d
    li.d $r12, 0x100000000
    li.d $r13, 0x200000000
    add.d $r14, $r12, $r13       # r14 = 0x300000000
    
    # 测试边界情况
    li.d $r29, 0x7FFFFFFFFFFFFFFF
    li.d $r30, 1
    add.d $r31, $r29, $r30       # 最大正数+1，溢出到负数
    
    # 测试负数运算
    li.d $r15, -1000
    li.d $r16, 2000
    add.d $r17, $r15, $r16     # r9 = 1000
    
    # 正常退出
    li.w $r11, 10
    syscall 0
