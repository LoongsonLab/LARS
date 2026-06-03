# 测试：64位斐波那契数列（使用 la 伪指令）

.data
    fibs:  .space 80              # 10 个 64 位斐波那契数
    size:  .word 10
    head:  .asciz "64-bit Fibonacci numbers (la version):\n"
    space: .asciz " "
    tail:  .asciz "\n"

.text
.globl main

main:
    # 加载数组基址和长度
    la $r12, fibs
    la $r13, size
    ld.w $r13, $r13, 0           # r13 = 10

    # fibs[0] = 1, fibs[1] = 1
    li.d $r14, 1
    st.d $r14, $r12, 0
    st.d $r14, $r12, 8

    # 剩余项数 = size - 2
    addi.d $r15, $r13, -2

fib_loop:
    ld.d $r16, $r12, 0           # fibs[n]
    ld.d $r17, $r12, 8           # fibs[n+1]
    add.d $r18, $r16, $r17       # fibs[n+2]
    st.d $r18, $r12, 16
    addi.d $r12, $r12, 8
    addi.d $r15, $r15, -1
    bgtz $r15, fib_loop

    # 打印标题
    la $r4, head
    li.w $r11, 4
    syscall 0

    # 逐项打印结果
    la $r12, fibs
    add.d $r15, $r0, $r13

print_loop:
    ld.d $r4, $r12, 0
    li.w $r11, 1
    syscall 0

    la $r4, space
    li.w $r11, 4
    syscall 0

    addi.d $r12, $r12, 8
    addi.d $r15, $r15, -1
    bgtz $r15, print_loop

    la $r4, tail
    li.w $r11, 4
    syscall 0

    li.w $r11, 10
    syscall 0
