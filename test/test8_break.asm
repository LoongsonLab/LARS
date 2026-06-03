# 测试8：Ecode=0xc, EsubCode=0 - 断点例外 (BRK)

.data
    test_data: .word 0x12345678

.text
.globl main

main:
    break 0                   # 触发断点例外
    
    li.w $a0, 2010
    li.w $a7, 1
    syscall 0
    li.w $a0, 10
    li.w $a7, 11
    syscall 0
    
    # 正常退出
    li.w $a7, 10
    syscall 0

