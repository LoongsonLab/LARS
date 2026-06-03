# 测试：64位加载双字指令 ld.d

.data
    dest: .space 16

.text
.globl main

main:
    la $r11, dest

    # 准备测试数据
    li.d $r12, 0x123456789ABCDEF0
    st.d $r12, $r11, 0
    
    # 测试64位加载双字 ld.d
    ld.d $r12, $r11, 0    # r12 = 0x123456789ABCDEF0
    
    # 测试偏移访问
    li.d $r13, 0xFEDCBA9876543210
    st.d $r13, $r11, 8
    ld.d $r13, $r11, 8    # r13 = 下一个quad值
    
    # 测试高地址访问
    st.d $r12, $r11, 0
    ld.d $r14, $r11, 0    # r14 = 0x123456789ABCDEF0
    
    # 正常退出
    li.w $r11, 10
    syscall 0
