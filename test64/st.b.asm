# 测试：存储字节指令 st.b

.data
    test_data: .byte 0, 0, 0, 0, 0, 0, 0, 0

.text
.globl main

main:
    la $r15, test_data

    # 测试存储字节 st.b
    li.d $r12, 0xEF
    st.b $r12, $r15, 0    # 存储字节
    
    # 测试偏移存储
    li.d $r13, 0x12
    st.b $r13, $r15, 7    # 存储到偏移7
    
    # 测试边界值
    li.d $r14, 0xFF
    st.b $r14, $r15, 4    # 存储最大字节
    
    # 正常退出
    li.w $r11, 10
    syscall 0
