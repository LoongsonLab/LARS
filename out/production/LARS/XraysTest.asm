.data 
	fib:.word 0x007FFFFF
	pi:.float 3.14
	f1:.word 0x00000001
	f2:.float 2.0
.text

	#sub.w $t1,$t2,$t3
	#addi.w $t1,$t2,1
	#ld.w $t1,$t2,2
	#st.w $t1,$t2,1
	#jirl $t1,$t2,0x1000
	#div.w $t1,$t2,$t3
	#bl 1
	#beq $t1,$t2,1
	#la $t1,fib
	#la $t2,f1
	#la $t3,f2
	#fadd.s $f0,$f1,$f3
	#fld.s $f1,$t1,0
	movgr2fcsr $fcsr0,$1
	fmadd.d $f1,$f2,$f3,$f4
	fld.s $f1,$t2,0
	fld.s $f2,$t3,0
	fdiv.s $f3,$f2,$f1
