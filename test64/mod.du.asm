# 测试：64位无符号取模指令 mod.du

.text
.globl main

main:
    # 测试64位无符号取模 mod.du
    li.d $r26, 10005
    li.d $r27, 1000
    mod.du $r28, $r26, $r27      # r28 = 5
    
    # 测试大数无符号取模
    li.d $r7, 0xFFFFFFFFFFFFFFFF
    li.d $r8, 0x100000000
    mod.du $r9, $r7, $r8    # r9 = 无符号余数
    
    # 测试边界值
    li.d $r29, 0x1000000000000
    li.d $r30, 0x100000000
    mod.du $r31, $r29, $r30      # r31 = 0
    
    # 正常退出
    li.w $r11, 10
    syscall 0
