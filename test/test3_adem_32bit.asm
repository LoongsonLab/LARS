# 测试3：Ecode=0x8, EsubCode=1 - 访存指令地址错误 (ADEM) - 32位

.data
    test_data: .word 0x12345678

.text
.globl main

main:
    # 字访问未对齐
    li.w $t0, 1
    ld.w $t1, $t0, 0          # 触发访存地址错误
    
    li.w $a0, 2003
    li.w $a7, 1
    syscall 0
    li.w $a0, 10
    li.w $a7, 11
    syscall 0
    
    # 正常退出
    li.w $a7, 10
    syscall 0

