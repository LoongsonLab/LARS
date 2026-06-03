# 测试12：Ecode=0x1, EsubCode=0 - load操作页无效例外 (PIL)

.data
    test_data: .word 0x12345678

.text
.globl main

main:
    # 尝试访问一个无效的内存地址
    lu12i.w $t0, 0xFFF       # 尝试访问高地址
    ori $t0, $t0, 0xFFC
    ld.w $t1, $t0, 0          # 可能触发页无效例外或地址越界
    
    li.w $a0, 2014
    li.w $a7, 1
    syscall 0
    li.w $a0, 10
    li.w $a7, 11
    syscall 0
    
    # 正常退出
    li.w $a7, 10
    syscall 0

