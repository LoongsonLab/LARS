.data
    d1:.double -1.57

.text
	la $t1,d1
	fld.d $f0,$t1,0
	fadd.d $f0,$f0,$f0