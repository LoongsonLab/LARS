# 测试：64位斐波那契数列（不使用 la 伪指令）

.data
    fibs: .space 80               # 10 个 64 位斐波那契数，默认从 0x10010000 开始
    size: .word 10                # 地址为 0x10010050

.text
.globl main

main:
    # 手动构造 fibs 与 size 的地址（默认数据段基址 0x10010000）
    lu12i.w $r1, 65552            # 0x10010000 >> 12
    ori $r12, $r1, 0             # r12 = &fibs

    lu12i.w $r1, 65552
    ori $r13, $r1, 80            # r13 = &size (0x10010050)
    ld.w $r13, $r13, 0           # r13 = size = 10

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

    # 读取结果进行简单校验：第 10 项应为 55
    lu12i.w $r1, 65552
    ori $r12, $r1, 0             # 重新指向 fibs 首地址
    ld.d $r23, $r12, 72          # r23 = fibs[9] = 55

    li.w $r11, 10
    syscall 0
