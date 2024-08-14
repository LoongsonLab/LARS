.data
	f0:.float 2.0
	f1:.float -3.25
	f2:.float 4.0
	
.text
	la $t1,f0
	fld.s $f0,$t1,0
	la $t1,f1
	fld.s $f1,$t1,0
	la $t1,f2
	fld.s $f2,$t1,0
	b loop
	frsqrt.s $f3,$f2
loop:
