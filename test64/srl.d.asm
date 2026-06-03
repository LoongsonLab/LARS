# 测试：64位逻辑右移指令 srl.d

.text
.globl main

main:
    # 测试64位逻辑右移 srl.d
    li.d $r15, 1024
    li.d $r16, 10
    srl.d $r17, $r15, $r16       # r17 = 1
    
    # 测试大数右移
    li.d $r23, 0x1000000000
    li.d $r24, 4
    srl.d $r25, $r23, $r24       # r25 = 0x100000000
    
    # 测试全1右移
    li.d $r29, 0xFFFFFFFFFFFFFFFF
    li.d $r30, 10
    srl.d $r31, $r29, $r30       # r31 = 0x003FFFFFFFFFFFFF
    
    # 正常退出
    li.w $r11, 10
    syscall 0
