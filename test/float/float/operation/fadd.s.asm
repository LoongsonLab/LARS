.data
	f1:.float -3.14
	
.text
	la $t1,f1
	fld.s $f0,$t1,0
	fadd.s $f0,$f0,$f0