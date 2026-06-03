# 测试：64位无符号除法指令 div.du

.text
.globl main

main:
    # 测试64位无符号除法 div.du
    li.d $r8, 1000000
    li.d $r9, 1000
    div.du $r10, $r8, $r9      # r10 = 1000
    
    # 测试大数无符号除法
    li.d $r7, 0xFFFFFFFFFFFFFFFF
    li.d $r8, 0x100000000
    div.du $r9, $r7, $r8    # r9 = 无符号商
    
    # 测试边界值
    li.d $r29, 0x1000000000000
    li.d $r30, 0x100000000
    div.du $r31, $r29, $r30      # r31 = 0x10000
    
    # 正常退出
    li.w $r11, 10
    syscall 0
