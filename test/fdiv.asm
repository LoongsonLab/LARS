.data 
	f1:.word 0x00000001
	f2:.float 2.0
	f3:.word 0x00000200

.text
	la $t1,f1
	la $t2,f2
	la $t3,f3
	ld.w $t3,$t3,0
	movgr2fcsr $f0,$t3
	fld.s $f1,$t1,0
	fld.s $f2,$t2,0
	fdiv.s $f3,$f1,$f2