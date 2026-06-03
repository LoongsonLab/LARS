# 测试：64位插入排序算法

.data
    arrays: .space 48              # 6 个 64 位元素
    length: .word 6
    before_msg: .asciz "Before sort: "
    after_msg:  .asciz "After sort: "
    space: .asciz " "
    newline: .asciz "\n"

.text
    .globl main

main:
    # 初始化静态测试数据
    la $r12, arrays
    li.d $r13, 42
    st.d $r13, $r12, 0
    li.d $r13, -7
    st.d $r13, $r12, 8
    li.d $r13, 1024
    st.d $r13, $r12, 16
    li.d $r13, 0
    st.d $r13, $r12, 24
    li.d $r13, 15
    st.d $r13, $r12, 32
    li.d $r13, -300
    st.d $r13, $r12, 40

    # 读取数组长度
    la $r13, length
    ld.w $r13, $r13, 0           # r13 = length

    # 打印排序前数组
    la $r4, before_msg
    li.w $r11, 4
    syscall 0

    li.d $r14, 0                 # i = 0
print_before_loop:
    beq $r14, $r13, start_sort
    slli.d $r15, $r14, 3
    add.d $r16, $r12, $r15
    ld.d $r4, $r16, 0
    li.w $r11, 1
    syscall 0

    la $r4, space
    li.w $r11, 4
    syscall 0

    addi.d $r14, $r14, 1
    b print_before_loop

start_sort:
    la $r4, newline
    li.w $r11, 4
    syscall 0

    li.d $r14, 1                 # i = 1
outer_loop:
    slt $r15, $r14, $r13         # i < length
    beq $r15, $r0, print_after

    slli.d $r16, $r14, 3
    add.d $r17, $r12, $r16
    ld.d $r18, $r17, 0           # key = arrays[i]
    addi.d $r19, $r14, -1        # j = i - 1

inner_loop:
    slti $r20, $r19, 0           # j < 0 ?
    bne $r20, $r0, insert_key

    slli.d $r21, $r19, 3
    add.d $r22, $r12, $r21
    ld.d $r23, $r22, 0           # arrays[j]
    slt $r24, $r18, $r23         # key < arrays[j]
    beq $r24, $r0, insert_key

    st.d $r23, $r22, 8           # arrays[j+1] = arrays[j]
    addi.d $r19, $r19, -1
    b inner_loop

insert_key:
    addi.d $r25, $r19, 1         # j + 1
    slli.d $r26, $r25, 3
    add.d $r27, $r12, $r26
    st.d $r18, $r27, 0

    addi.d $r14, $r14, 1
    b outer_loop

print_after:
    la $r4, after_msg
    li.w $r11, 4
    syscall 0

    li.d $r14, 0                 # i = 0
print_after_loop:
    beq $r14, $r13, program_end
    slli.d $r15, $r14, 3
    add.d $r16, $r12, $r15
    ld.d $r4, $r16, 0
    li.w $r11, 1
    syscall 0

    la $r4, space
    li.w $r11, 4
    syscall 0

    addi.d $r14, $r14, 1
    b print_after_loop

program_end:
    la $r4, newline
    li.w $r11, 4
    syscall 0

    li.w $r11, 10
    syscall 0
