# 测试7：Ecode=0xb, EsubCode=0 - 系统调用例外 (SYS)

.data
    test_data: .word 0x12345678

.text
.globl main

main:
    li.w $a7, 9999            # 无效的syscall号
    syscall 0                 # 触发系统调用例外
    
    li.w $a0, 2009
    li.w $a7, 1
    syscall 0
    li.w $a0, 10
    li.w $a7, 11
    syscall 0
    
    # 正常退出
    li.w $a7, 10
    syscall 0

