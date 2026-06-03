.data
	d1:.double 2
	d2:.double 3.25

.text
	la $t1,d1
	fld.d $f0,$t1,0
	la $t1,d2
	fld.d $f1,$t1,0
	fmul.d $f0,$f1,$f0