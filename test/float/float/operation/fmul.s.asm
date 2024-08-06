.data
	f1:.float 2
	f2:.float 3.25
	
.text
	la $t1,f1
	fld.s $f0,$t1,0
	la $t1,f2
	fld.s $f1,$t1,0
	fmul.s $f0,$f1,$f0