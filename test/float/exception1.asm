.data 
	f1:.float 3.14
	w1:.word 0x00000001

.text 
	la $t1,f1
	fld.s $f0,$t1,0
	la $t1,w1
	ld.w $t1,($t1)
	movgr2fcsr $fcsr0,$t1
	fadd.s $f1,$f1,$f0
	fadd.s $f1,$f1,$f0
	fadd.s $f1,$f1,$f0
	fadd.s $f1,$f1,$f0
	fadd.s $f1,$f1,$f0
