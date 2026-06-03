# 测试13：Ecode=0x2, EsubCode=0 - store操作页无效例外 (PIS)

.data
    test_data: .word 0x12345678

.text
.globl main

main:
    lu12i.w $t0, 0xFFF
    ori $t0, $t0, 0xFFC
    li.w $t1, 999
    st.w $t1, $t0, 0          # 可能触发页无效例外或地址越界
    
    li.w $a0, 2015
    li.w $a7, 1
    syscall 0
    li.w $a0, 10
    li.w $a7, 11
    syscall 0
    
    # 正常退出
    li.w $a7, 10
    syscall 0

