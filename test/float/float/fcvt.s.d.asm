.data
	f0:.float -2.5
	f1:.float 3.25
	f2:.float 4.0
	d1:.double 0.0
	d2:.double 2.0
	f3:.word 0x7FF80000
	f4:.word 0x00000001
	
.text
	la $t1,d2
	fld.d $f0,$t1,0
	la $t1,f1
	fld.s $f1,$t1,0
	la $t1,f2
	fld.s $f2,$t1,0
	la $t1,f3
	fld.d $f4,$t1,0
	fcmp.clt.s $fcc1,$f0,$f1
	li.w $t0,1
	#fcvt.d.s $f0,$f4
