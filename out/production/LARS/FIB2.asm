li.w $a7, 5
syscall 0
move $a0, $a7
bl fib
li.w $t8 2
li.w $t7,1

move $a0, $a7
li.w $a7, 1
syscall 0
li.w $a7, 10
syscall 0
 
fib:
	beq $a0, $t7,fend
	beq $a0, $t8, fend
	addi.w $sp, $sp, -16
	st.w $ra, $sp,0
	st.w $a0, $sp,12
	
	addi.w $a0, $a0, -1
	bl fib
	st.w $a7, $sp,4
	ld.w $a0, $sp,12
	addi.w $a0, $a0, -2
	bl fib
	st.w $a7, $sp,8
	
	ld.w $ra, $sp,0
	ld.w $t0, $sp,4
	ld.w $t1, $sp,8
	add.w $a7, $t0, $t1
	addi.w $sp, $sp, 16
	jr $ra
	
	fend:
		li $a7, 1
		jr $ra