.data 
	fib:.word 0x7F810000
	pi:.float 3.14
.text

	#sub.w $t1,$t2,$t3
	#addi.w $t1,$t2,1
	#ld.w $t1,$t2,2
	#st.w $t1,$t2,1
	#jirl $t1,$t2,0x1000
	#div.w $t1,$t2,$t3
	#bl 1
	#beq $t1,$t2,1
	la $t1,fib
	#fadd.s $f0,$f1,$f3
	fld.s $f1,$t1,0
	fadd.s $f2,$f1,$f1
	fadd.s $f2,$f2,$f1
	fadd.s $f2,$f2,$f1
	fadd.s $f2,$f2,$f1
