# 测试：64位除法指令 div.d

.text
.globl main

main:
    # 测试64位除法 div.d
    li.d $r5, 1000000
    li.d $r6, 1000
    div.d $r7, $r5, $r6       # r7 = 1000
    
    # 测试负数除法
    li.d $r7, -2000
    li.d $r8, 1000
    div.d $r9, $r7, $r8     # r9 = -2
    
    # 测试大数除法
    li.d $r29, 0x1000000000000
    li.d $r30, 0x100000000
    div.d $r31, $r29, $r30       # r31 = 0x10000
    
    # 正常退出
    li.w $r11, 10
    syscall 0
