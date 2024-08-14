.data
	d0:.double 9.0

.text
	la $t1,d0
	fld.d $f0,$t1,0
	frsqrt.d $f1,$f0
