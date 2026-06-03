# 测试：存储字指令 st.w

.data
    test_data: .word 0, 0, 0

.text
.globl main

main:
    la $r15, test_data

    # 测试存储字 st.w
    li.d $r12, 0x78563412
    st.w $r12, $r15, 0    # 存储字
    
    # 测试偏移存储
    li.d $r13, 0xFEDCBA98
    st.w $r13, $r15, 4    # 存储到偏移4
    
    # 测试边界值
    li.d $r14, 0xFFFFFFFF
    st.w $r14, $r15, 8    # 存储最大字
    
    # 正常退出
    li.w $r11, 10
    syscall 0
