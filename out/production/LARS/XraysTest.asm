.data 
	fib:.word 12
.text

	#sub.w $t1,$t2,$t3
	#addi.w $t1,$t2,1
	#ld.w $t1,$t2,2
	#st.w $t1,$t2,1
	#jirl $t1,$t2,0x1000
	#div.w $t1,$t2,$t3
	#bl 1
	beq $t1,$t2,1
