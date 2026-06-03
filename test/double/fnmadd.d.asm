.data
	d0:.double 2.0
	d1:.double 3.25
	d2:.double 4.0

.text
	la $t1,d0
	fld.d $f0,$t1,0
	la $t1,d1
	fld.d $f1,$t1,0
	la $t1,d2
	fld.d $f2,$t1,0
	fnmadd.d $f3,$f0,$f1,$f2