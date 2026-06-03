# 测试：64位立即数算术右移指令 srai.d

.text
.globl main

main:
    # 测试64位立即数算术右移 srai.d
    li.d $r25, 1024
    srai.d $r26, $r25, 10     # r26 = 1
    
    # 测试负数算术右移
    li.d $r23, -1024
    srai.d $r25, $r23, 10     # r25 = -1 (符号保持)
    
    # 测试最大移位量
    li.d $r31, 0xFFFFFFFFFFFFFFFF
    srai.d $r7, $r31, 63      # r7 = 0xFFFFFFFFFFFFFFFF (符号扩展)
    
    # 测试边界情况
    li.d $r29, 0x8000000000000000
    srai.d $r30, $r29, 1      # r30 = 0xC000000000000000 (符号保持)
    
    # 正常退出
    li.w $r11, 10
    syscall 0
