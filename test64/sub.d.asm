# 测试：64位减法指令 sub.d

.text
.globl main

main:
    # 测试64位减法 sub.d
    li.d $r15, 0x500000000
    li.d $r16, 0x200000000
    sub.d $r17, $r15, $r16       # r17 = 0x300000000
    
    # 测试负数减法
    li.d $r7, 2000
    li.d $r8, 3000
    sub.d $r9, $r7, $r8     # r9 = -1000
    
    # 测试边界情况
    li.d $r29, 0x8000000000000000
    li.d $r30, 1
    sub.d $r31, $r29, $r30       # 最小负数-1，溢出到最大正数
    
    # 正常退出
    li.w $r11, 10
    syscall 0
