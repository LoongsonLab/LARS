.data
	d0:.double 2.0

.text
	la $t1,d0
	fld.d $f0,$t1,0
	fclass.d $f1,$f0
