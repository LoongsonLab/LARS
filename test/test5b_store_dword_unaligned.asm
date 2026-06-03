# 测试5b：Ecode=0x8 - 存储双字未对齐 (64位)

.data
    test_data: .word 0x12345678

.text
.globl main

main:
    li.w $t0, 5
    li.w $t1, 12345
    st.d $t1, $t0, 0          # 触发64位地址错误
    
    li.w $a0, 2007
    li.w $a7, 1
    syscall 0
    li.w $a0, 10
    li.w $a7, 11
    syscall 0
    
    # 正常退出
    li.w $a7, 10
    syscall 0

