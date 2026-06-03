# 测试：64位存储双字指令 st.d

.data
    dest: .space 24
    src: .space 8

.text
.globl main

main:
    la $r20, src
    la $r21, dest

    # 准备源数据
    li.d $r12, 0x123456789ABCDEF0
    st.d $r12, $r20, 0
    
    # 测试64位存储双字 st.d
    ld.d $r12, $r20, 0         # 加载源数据
    st.d $r12, $r21, 0         # 存储到dest
    
    # 测试偏移存储
    li.d $r13, 0xFEDCBA9876543210
    st.d $r13, $r21, 8         # 存储到dest+8
    
    # 测试边界值
    li.d $r14, 0x7FFFFFFFFFFFFFFF
    st.d $r14, $r21, 16        # 存储最大正数
    
    # 正常退出
    li.w $r11, 10
    syscall 0
