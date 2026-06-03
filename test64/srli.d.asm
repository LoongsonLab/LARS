# 测试：64位立即数逻辑右移指令 srli.d

.text
.globl main

main:
    # 测试64位立即数逻辑右移 srli.d
    li.d $r23, 1024
    srli.d $r24, $r23, 10     # r24 = 1
    
    # 测试全1右移
    li.d $r29, 0xFFFFFFFFFFFFFFFF
    srli.d $r30, $r29, 10     # r30 = 0x003FFFFFFFFFFFFF
    
    # 测试最大移位量
    li.d $r31, 0xFFFFFFFFFFFFFFFF
    srli.d $r7, $r31, 63      # r7 = 0x0000000000000001
    
    # 正常退出
    li.w $r11, 10
    syscall 0
