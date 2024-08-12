.data
	d0:.double 2.0
	d1:.double -3.25

.text
	la $t1,d0
	fld.d $f0,$t1,0
	la $t1,d1
	fld.d $f1,$t1,0
	fcopysign.d $f2,$f0,$f1
