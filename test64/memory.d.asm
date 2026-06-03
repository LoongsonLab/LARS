# 测试：64位内存访问指令

.data
    # 定义测试数据
    byte_data:    .byte 0x12, 0x34, 0x56, 0x78, -102, -68, -34, -16
    half_data:    .half 0x1234, 0x5678, -25924, -8464
    word_data:    .word 0x12345678, 0x9ABCDEF0
    dword_data:   .space 16
    
    # 定义缓冲区
    byte_buffer:  .space 16
    half_buffer:  .space 16
    word_buffer:  .space 16
    dword_buffer: .space 32
    
    # 未对齐测试数据
    unaligned_data: .byte 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x77, -120

.text
.globl main

main:
    # 准备测试数据
    li.d $r12, 0x123456789ABCDEF0
    li.d $r13, 0xFEDCBA9876543210
    la $r14, dword_data
    st.d $r12, $r14, 0
    st.d $r13, $r14, 8
    
    # 测试64位加载双字 ld.d
    la $r12, dword_data
    ld.d $r13, $r12, 0          # r13 = 0x123456789ABCDEF0
    ld.d $r14, $r12, 8          # r14 = 0xFEDCBA9876543210
    
    # 测试64位存储双字 st.d
    li.d $r15, 0x1111222233334444
    la $r16, dword_buffer
    st.d $r15, $r16, 0          # 存储到dword_buffer
    
    # 测试加载字节 ld.b
    la $r17, byte_data
    ld.b $r18, $r17, 0          # r18 = 0x0000000000000012
    ld.b $r19, $r17, 7          # r19 = 0xFFFFFFFFFFFFFFF0
    
    # 测试存储字节 st.b
    li.d $r20, 0xAA
    la $r21, byte_buffer
    st.b $r20, $r21, 0          # 存储0xAA到byte_buffer
    st.b $r20, $r21, 8          # 存储0xAA到byte_buffer+8
    
    # 测试加载半字 ld.h
    la $r12, half_data
    ld.h $r13, $r12, 0          # r13 = 0x0000000000001234
    ld.h $r14, $r12, 2          # r14 = 0x0000000000005678
    
    # 测试存储半字 st.h
    li.d $r15, 0x5678
    la $r16, half_buffer
    st.h $r15, $r16, 0          # 存储0x5678到half_buffer
    st.h $r15, $r16, 4          # 存储0x5678到half_buffer+4
    
    # 测试加载字 ld.w
    la $r17, word_data
    ld.w $r18, $r17, 0          # r18 = 0x0000000012345678
    ld.w $r19, $r17, 4          # r19 = 0xFFFFFFFF9ABCDEF0
    
    # 测试存储字 st.w
    li.d $r20, 0x9ABCDEF0
    la $r21, word_buffer
    st.w $r20, $r21, 0          # 存储0x9ABCDEF0到word_buffer
    st.w $r20, $r21, 8          # 存储0x9ABCDEF0到word_buffer+8
    
    # 测试无符号加载字节 ld.bu
    la $r12, byte_data
    ld.bu $r13, $r12, 0         # r13 = 0x0000000000000012
    ld.bu $r14, $r12, 7         # r14 = 0x00000000000000F0
    
    # 测试无符号加载半字 ld.hu
    la $r15, half_data
    ld.hu $r16, $r15, 0         # r16 = 0x0000000000001234
    ld.hu $r17, $r15, 2         # r17 = 0x0000000000005678
    
    # 测试偏移量访问
    la $r12, dword_data
    ld.d $r13, $r12, 0          # 基址访问
    ld.d $r14, $r12, 8          # 正偏移访问
    
    # 测试对齐访问
    la $r15, dword_buffer
    st.d $r13, $r15, 0          # 对齐存储
    st.d $r14, $r15, 8          # 对齐存储
    st.d $r13, $r15, 16         # 对齐存储
    
    # 测试边界值
    li.d $r16, 0x7FFFFFFFFFFFFFFF
    la $r17, dword_buffer
    st.d $r16, $r17, 0          # 存储最大正数
    
    li.d $r18, 0x8000000000000000
    st.d $r18, $r17, 8          # 存储最小负数
    
    # 测试零值
    li.d $r19, 0
    st.d $r19, $r17, 16         # 存储零
    
    # 测试全1值
    li.d $r20, 0xFFFFFFFFFFFFFFFF
    st.d $r20, $r17, 24         # 存储全1
    
    # 读取并验证
    ld.d $r21, $r17, 0          # r21 = 0x7FFFFFFFFFFFFFFF
    ld.d $r12, $r17, 8          # r12 = 0x8000000000000000
    ld.d $r13, $r17, 16         # r13 = 0x0000000000000000
    ld.d $r14, $r17, 24         # r14 = 0xFFFFFFFFFFFFFFFF
    
    # 测试混合大小访问
    la $r15, byte_buffer
    st.b $r16, $r15, 0          # 存储字节
    st.h $r17, $r15, 2          # 存储半字
    st.w $r18, $r15, 4          # 存储字
    st.d $r19, $r15, 8          # 存储双字
    
    # 读取验证
    ld.b $r20, $r15, 0          # 读取字节
    ld.h $r21, $r15, 2          # 读取半字
    ld.w $r12, $r15, 4          # 读取字
    ld.d $r13, $r15, 8          # 读取双字
    
    # 测试立即数偏移
    la $r14, dword_data
    ld.d $r15, $r14, 0          # r15 = 0x123456789ABCDEF0
    ld.d $r16, $r14, 8          # r16 = 0xFEDCBA9876543210
    
    # 测试高地址缓冲区内访问
    la $r12, dword_buffer
    ld.d $r17, $r12, 0
    ld.d $r18, $r12, 8
    
    # 测试边界对齐
    la $r12, dword_buffer
    st.d $r13, $r12, 0          # 8字节对齐
    st.d $r13, $r12, 8          # 8字节对齐
    st.d $r13, $r12, 16         # 8字节对齐
    st.d $r13, $r12, 24         # 8字节对齐
    
    # 正常退出
    li.w $r11, 10
    syscall 0
