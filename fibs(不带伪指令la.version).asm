.data
    fibs: .word 0:12
    size: .word 12
.text
    lu12i.w $ra, 65552
    ori $t0, $ra, 0
    lu12i.w $ra, 65552
    ori $t5, $ra, 48
    ld.w $t5, $t5, 0
    lu12i.w $ra, 0
    ori $t2, $ra, 1
    st.w $t2, $t0, 0
    st.w $t2, $t0, 4
    addi.w $t1, $t5, -2

loop:
    ld.w $t3, $t0, 0
    ld.w $t4, $t0, 4
    add.w $t2, $t3, $t4
    st.w $t2, $t0, 8
    addi.w $t0, $t0, 4
    addi.w $t1, $t1, -1
    blt $zero, $t1, -7
    lu12i.w $ra, 65552
    ori $a0, $ra, 0
    add.w $a1, $zero, $t5
    b 0

# print标签下的代码用于打印斐波那契数的标题
.data
    head: .asciz "The Fibonacci numbers are:"
    space:.asciz " \n"
.text

print:
    add.w $t0, $zero, $a0
    add.w $t1, $zero, $a1

out:
    lu12i.w $ra, 65552
    ori $a7, $ra, 53
    lu12i.w $ra, 0
    ori $a7, $ra, 4
    syscall 0
    ld.w $a0, $t0, 0
    lu12i.w $ra, 0
    ori $a7 $ra, 1
    syscall 0
    lu12i.w $ra, 65552
    ori $a0, $ra, 52
    lu12i.w $ra, 0
    ori $a7, $ra, 4
    syscall 0
    addi.w $t0, $t0, 4
    addi.w $t1, $t1, -1
    blt $zero, $t1, -12
    b 0

exit:
    lu12i.w $ra, 0
    ori $a7, $ra, 10
    syscall 0