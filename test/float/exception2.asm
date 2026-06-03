.data 
	w1:.word 0xff800000
	w2:.word 0
	w3:.word 0x00000300
	f1:.double 2.0

.text 
	la $t1,w1
	fld.s $f0,$t1,0 
	la $t1,f1
	fld.s $f1,$t1,0
	la $t1,w3
	ld.w $t1,($t1)
	movgr2fcsr $fcsr0,$t1
	fadd.s $f0,$f0,$f0
	#fdiv.s $f2,$f0,$f11
