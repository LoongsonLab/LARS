# 测试：64位取模指令 mod.d

.text
.globl main

main:
    # 测试64位取模 mod.d
    li.d $r23, 10005
    li.d $r24, 1000
    mod.d $r25, $r23, $r24       # r25 = 5
    
    # 测试负数取模
    li.d $r7, -2005
    li.d $r8, 1000
    mod.d $r9, $r7, $r8     # r9 = -5
    
    # 测试边界情况
    li.d $r29, 0x8000000000000000
    li.d $r30, 1000
    mod.d $r31, $r29, $r30       # r31 = 取模结果
    
    # 正常退出
    li.w $r11, 10
    syscall 0
