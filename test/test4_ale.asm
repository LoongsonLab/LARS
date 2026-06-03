# 测试4：Ecode=0x9, EsubCode=0 - 地址非对齐例外 (ALE)

.data
    test_data: .word 0x12345678

.text
.globl main

main:
    # 半字访问未对齐
    li.w $t0, 1
    ld.h $t1, $t0, 0          # 触发地址非对齐例外
    
    li.w $a0, 2005
    li.w $a7, 1
    syscall 0
    li.w $a0, 10
    li.w $a7, 11
    syscall 0
    
    # 正常退出
    li.w $a7, 10
    syscall 0

