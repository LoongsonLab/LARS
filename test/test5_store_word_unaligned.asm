# 测试5：Ecode=0x8 - 存储字未对齐 (32位)

.data
    test_data: .word 0x12345678

.text
.globl main

main:
    li.w $t0, 3
    li.w $t1, 12345
    st.w $t1, $t0, 0          # 触发地址错误
    
    li.w $a0, 2006
    li.w $a7, 1
    syscall 0
    li.w $a0, 10
    li.w $a7, 11
    syscall 0
    
    # 正常退出
    li.w $a7, 10
    syscall 0

