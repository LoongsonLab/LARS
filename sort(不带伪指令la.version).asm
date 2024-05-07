.data
	arrays:.word 0:12
.text
    lu12i.w $ra, 65552
    ori $a6, $ra, 0

getLength:
    lu12i.w $ra, 0
    ori $a7, $ra, 5
    syscall 0
    add.w  $t0,$zero,$a0
    lu12i.w $ra, 0
    ori $a2, $ra, 0
    add.w $a3, $zero, $a6

getNumber:
    beq $a2, $t0, 7
    lu12i.w $ra, 0
    ori $a7, $ra, 5
    syscall 0
    st.w $a0, $a3, 0
    addi.w $a3, $a3, 4
    addi.w $a2, $a2, 1
    b -8

deliverParam:
    add.w $a0, $zero, $a6
    add.w $a1, $zero, $t0
    b 0

sort:
    addi.w $sp, $sp, -20
    addi.w $sp, $sp, -20
    st.w $ra, $sp, 16
    st.w $s3, $sp, 12
    st.w $s2, $sp, 8
    st.w $s1, $sp, 4
    st.w $s0, $sp, 0

    add.w $s2, $zero, $a0
    add.w $s3, $zero, $a1
    lu12i.w $ra, 0
    ori $s0, $ra, 0

for1tst:
    slt  $t0, $s0, $s3
    beq  $t0, $zero, exit1
    addi.w $s1, $s0, -1
    slli.w $t5, $s0, 2
    add.w $t6, $t5, $s2
    ld.w $t7, $t6, 0

for2tst:
    slti $t0, $s1, 0
    bne $t0, $zero, 12
    slli.w $t1, $s1, 2
    add.w $t2, $s2, $t1
    ld.w $t3, $t2, 0
    ld.w $t4, $t2, 4
    slt $t0, $t4, $t3
    beq $t0, $zero, 6
    bl 2
    addi.w $s1, $s1, -1
    b -11

swap:
    st.w $t3, $t2, 4
    st.w $t4, $t2, 0
    jirl $zero, $ra, 0

exit2:
    addi.w $s0, $s0, 1
    slli.w $t5, $s1, 2
    add.w $t5, $t5, $s2
    st.w $t7, $t5, 4
    b -25

exit1:
    ld.w $s0, $sp, 0
    ld.w $s1, $sp, 4
    ld.w $s2, $sp, 8
    ld.w $s3, $sp, 12
    ld.w $ra, $sp, 16
    addi.w $sp, $sp, 20