# 测试6：Ecode=0x9 - 存储半字未对齐

.data
    test_data: .word 0x12345678

.text
.globl main

main:
    li.w $t0, 1
    li.w $t1, 123
    st.h $t1, $t0, 0          # 触发地址非对齐例外
    
    li.w $a0, 2008
    li.w $a7, 1
    syscall 0
    li.w $a0, 10
    li.w $a7, 11
    syscall 0
    
    # 正常退出
    li.w $a7, 10
    syscall 0

